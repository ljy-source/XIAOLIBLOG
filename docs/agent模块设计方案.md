# 博客系统 Agent 模块设计方案

> 基于现有 `d:/blog` 项目（Spring Boot 3.2.5 + Vue3/Vite + MyBatis-Plus + Redis）的 Agent 模块设计。
> 目标：在不破坏现有架构、不引入重依赖的前提下，为博客增加"可被集成的 AI 能力"——既能在编辑器里辅助写作，也能作为一个可对话的站点助手。

---

## 1. 定位与目标

| 维度 | 说明 |
| --- | --- |
| 要解决什么 | 写作效率低（摘要/标签/润色靠手撸）、站点缺互动（访客无法就博客内容提问）。 |
| 形态 | 后端 `modules/agent` 模块（LLM 客户端 + Agent 编排 + 工具），前端编辑器面板 + 全局对话浮窗。 |
| 核心价值 | 1) 编辑器"AI 助手"提升发文体验；2) 站点"AI 对话"增强互动；3) 可插拔 `AgentTool` 抽象，未来能接搜索/统计/网页等工具，是一个**真·Agent**而非薄封装。 |
| 不做什么 | 不引入 `spring-ai` 全家桶（版本/学习成本高，且项目本身偏手写风格）；不做训练/微调；不做敏感数据外发。 |

**为什么不用 spring-ai**：本项目是教学/演示型博客，追求可控与可解释。`RestClient`(Boot 3.2 原生) + 自写 ReAct 循环更贴合现有"手写一切"的工程风格，也利于沉淀知识。若日后要接向量库/RAG，再平滑迁移到 spring-ai 也不迟。

---

## 2. 总体架构

```
                 ┌─────────────── 前端 blog-web ───────────────┐
                 │  PostEditor.vue  AI 面板                      │
                 │  components/AgentChat.vue  全局浮窗           │
                 │  api/agent.js                                │
                 └───────────────────┬──────────────────────────┘
                                     │  /api/v1/user/agent/*  (JSON)
                                     │  /api/v1/agent/chat     (SSE 流式)
                 ┌───────────────────▼──────────────────────────┐
                 │            后端 blog-server                   │
                 │  controller/  AgentController / AgentChatController
                 │  service/     ArticleAssistantService         │
                 │               ChatService (记忆 + 流式)        │
                 │               AgentService (ReAct 编排)        │
                 │  tool/        AgentTool 接口 + 内置工具注册表    │
                 │  client/      AgentClient (RestClient 封装)     │
                 │  config/      AgentProperties + AutoConfig     │
                 └───┬───────────┬───────────────┬───────────────┘
                     │           │               │
              ┌──────▼───┐ ┌─────▼─────┐   ┌──────▼──────┐
              │ LLM API  │ │  Redis    │   │ 现有模块     │
              │(OpenAI   │ │ 记忆/限流  │   │ Article/... │
              │ 兼容协议) │ │           │   │ (工具可调用) │
              └──────────┘ └───────────┘   └─────────────┘
```

**LLM 协议选择**：采用 **OpenAI 兼容的 `/chat/completions`** 协议。这样一份代码可适配 OpenAI、DeepSeek、通义千问、Kimi、本地 Ollama 等几乎所有主流服务，靠配置切换。

**零新增 Maven 依赖**：`RestClient`(spring-web 自带)、`SseEmitter`(spring-webmvc 自带)、`fastjson2`(已引入)、Redis(已引入) 全部现成。仅新增业务代码。

---

## 3. 配置设计（沿用 `blog.*` 命名空间）

`application.yml` 新增：

```yaml
blog:
  agent:
    enabled: false                 # 默认关闭；设为 true 且配置了 api-key 后生效
    provider: openai               # openai | deepseek | qwen | ollama | custom
    base-url: https://api.openai.com/v1   # 兼容服务的 base-url
    api-key: ${BLOG_AGENT_API_KEY:}       # 必须走环境变量，禁止硬编码
    model: gpt-4o-mini
    temperature: 0.7
    max-tokens: 1024
    timeout-seconds: 30
    max-iterations: 5              # Agent 循环最大轮次，防失控
    conversation-ttl-minutes: 30   # 对话记忆 Redis TTL
    public-chat: false             # true 时 /agent/chat 对访客开放(需配限流)
    mock: false                    # 无 key 的本地演示模式(规则生成，见 §7)
```

> 密钥通过 `BLOG_AGENT_API_KEY` 环境变量注入，与现有 `BLOG_JWT_SECRET` 做法一致，符合安全评审要求。

---

## 4. 核心抽象

### 4.1 低层客户端 `AgentClient`
封装对 LLM 的两次调用：
- `ChatCompletionResult complete(List<ChatMessage> msgs, List<ToolDefinition> tools)` —— 一次性返回。
- `void stream(List<ChatMessage> msgs, Consumer<String> onDelta, ...)` —— SSE 流式，用 `RestClient` 的 `exchangeToMono`/响应式或在 `@RestController` 里用 `SseEmitter` 推送。

用 `fastjson2` 解析 OpenAI 协议 JSON；超时/错误统一转成 `BizException`，由全局异常处理返回业务码。

### 4.2 工具抽象 `AgentTool`（Agent 的灵魂）
```java
public interface AgentTool {
    String name();                       // 如 "search_articles"
    String description();                // 给 LLM 看的能力说明
    Map<String,Object> parameters();     // JSON Schema 描述入参
    String execute(Map<String,Object> args);  // 本地执行，返回观察结果文本
}
```
`AgentToolRegistry` 收集所有 `AgentTool` Bean。这是"可被丰富"的关键——加一个新能力只需写一个实现类。

### 4.3 编排器 `AgentService`（ReAct 循环）
```
循环(最多 max-iterations):
  1. 调 AgentClient.complete(messages + tools)
  2. 若回复含 tool_calls:
       对每个调用: registry.get(name).execute(args)
       把 {role:tool, tool_call_id, content:结果} 追加进 messages
       继续循环
  3. 否则: 返回最终 content
```
这就是一个**标准的 ReAct Agent**：LLM 决定"要不要调工具、调哪个、传什么参"，后端执行后把结果喂回，直到产出终态答案。

### 4.4 高层服务
- `ArticleAssistantService`：基于 `AgentService.complete()` 封装**一次性**写作辅助（无需工具循环）。
- `ChatService`：对话场景，负责**记忆**（从 Redis 取历史→拼 system prompt→调 `AgentClient.stream()`→写回 Redis）+ 流式推送。

---

## 5. 内置工具集（v1，RAG-lite）

| 工具 | 说明 | 调用现有能力 |
| --- | --- | --- |
| `search_articles` | 按关键词搜博客文章 | `ArticleService` / 现有 search |
| `get_article` | 取某篇文章标题+摘要+正文片段 | `ArticleService.getDetail` |
| `get_site_stats` | 取站点概览(文章数/分类/标签) | `ArticleService.overview` |
| `get_current_time` | 返回当前日期/时间/星期 | 无需外部依赖（Java `LocalDateTime`） |
| `get_weather` | 查城市当前天气(气温/体感/湿度/风速/天气/温度区间) | Open-Meteo 地理编码+预报（**免 API Key**） |
| `web_fetch` | 抓网页提取可读正文(去 HTML/脚本/样式) | JDK `HttpClient`（**免 API Key**，带 SSRF 基础防护） |

> 对话助手因此能"读懂"你的博客再回答，而不是瞎编——这是轻量 RAG。后两个为外部工具，均受 `blog.agent.tools.{weather,web}.enabled` 配置门控（默认开启），离线可一键关闭。

---

## 6. API 契约

### 6.1 编辑辅助（`/api/v1/user/agent/**`，需登录）
```http
POST /api/v1/user/agent/summary
{ "title":"...", "content":"# markdown..." }
→ { "summary":"由 AI 生成的摘要..." }

POST /api/v1/user/agent/tags
{ "title":"...", "content":"...", "topN": 5 }
→ { "tags":["Spring Boot","Redis","安全"] }

POST /api/v1/user/agent/polish
{ "title":"...", "content":"..." }
→ { "content":"润色后的 markdown" }

POST /api/v1/user/agent/translate
{ "content":"...", "targetLang":"en" }
→ { "content":"translated markdown" }
```
返回统一包 `Result<T>`（与 `ArticleController` 风格一致）。

### 6.2 站点对话（`/api/v1/agent/chat`，SSE 流式）
```http
POST /api/v1/agent/chat
{ "message":"你们博客讲 Spring Security 的那篇讲了啥?", "conversationId":"可选" }
→ text/event-stream:
   data: {"type":"delta","content":"那篇主要讲了"}
   data: {"type":"delta","content":"JWT 与过滤器链..."}
   data: {"type":"done"}
```
`public-chat=false` 时该接口需登录（`SecurityUtil.getCurrentUserId()` 做记忆 key）；`true` 时进白名单但走限流。

---

## 7. 无 Key 的本地演示模式（mock）

为让功能在**没有 LLM key 的开发环境**也能端到端跑通并演示，提供 `mock: true`：
- `summary`：取正文首段前 100 字。
- `tags`：基于标题/正文高频技术词（正则+停用词）提取 topN。
- `polish`/`translate`：原样返回并加 `[mock]` 标记。
- `chat`：基于 `search_articles` 工具返回"我找到这些相关文章：…"的规则回复。

> 这样评审/演示不烧钱，真实环境切 `mock:false` + 配 key 即生效。

---

## 8. 前端设计

### 8.1 `api/agent.js`（沿用 `request` 封装）
- `genSummary/genTags/polish/translate`：普通 POST，走现有 axios 拦截器（自动带 token、统一错误提示）。
- `chatStream(message, onDelta, onDone)`：用**原生 fetch + ReadableStream**消费 SSE（axios 拦截器默认返回 `res.data`，不适合流式；SSE 单独处理）。

### 8.2 编辑器集成 `PostEditor.vue`
在表单中新增"🤖 AI 助手"折叠面板：
- 按钮：生成摘要 / 建议标签 / 润色全文。
- 结果区展示，提供"应用"按钮把结果回填到 `summary` 文本框、`tags` 选择器等对应字段。
- 调用前 `loading` 态，失败走 `ElMessage` 提示。

### 8.3 全局对话浮窗 `components/AgentChat.vue`
- 固定在右下角的悬浮按钮，点击展开聊天面板（与博客主题风格一致）。
- 挂载点：`layouts/DefaultLayout.vue` 内引入一次，全局可用。
- 逐字流式渲染（消费 §6.2 的 SSE）。

---

## 9. 安全与护栏（呼应此前安全评审）

1. **鉴权**：编辑类接口走 `/api/v1/user/**`（已 `authenticated()`）；对话类默认需登录，开放时进白名单但加限流。
2. **限流（顺便补历史缺口）**：基于 Redis 实现轻量 `@RateLimit` 注解（key=用户ID/IP，窗口+阈值），在 agent 接口上落地——可顺手把之前"全局 rate-limit 未落地"的尾巴收掉（至少 agent 维度）。
3. **输入上限**：content 长度封顶（如 8000 字），防止超长请求拖垮 token。
4. **默认关闭**：`enabled=false` 时接口返回 503 + 友好提示，应用无 key 也能正常启动，不影响现有功能。
5. **密钥不落代码**：只走环境变量。
6. **不回显系统提示/工具细节**给前端。

---

## 10. 与现有模块的关系

- **复用**：`SecurityUtil`、`Result`/`PageResult`、RedisTemplate、异常处理、`fastjson2`、`commonmark`/`jsoup`（可复用做内容清洗）。
- **不改动**：article/comment/user 等既有模块保持原样；agent 仅新增一个 `modules/agent` 包 + 少量配置 + SecurityConfig 白名单微调。
- **降级**：agent 全部失败时（网络/超时），编辑辅助返回明确错误，不影响用户手动发文；对话浮窗可静默降级。

---

## 11. 实施路线（每阶段可独立交付）

| 阶段 | 内容 | 交付物 | 风险 |
| --- | --- | --- | --- |
| **Phase 1** | 后端核心：`AgentProperties`+`AutoConfig`、`AgentClient`、`AgentService`(ReAct)、`ArticleAssistantService`、4 个编辑接口、`mock` 模式、配置、单元测试 | 后端可独立编译；无 key 也能返回 mock 结果 | 低 |
| **Phase 2** | 前端编辑器：`api/agent.js` + `PostEditor.vue` AI 面板 | 编辑器可用 AI 生成摘要/标签/润色并回填 | 低 |
| **Phase 3** | Agent 对话：`AgentTool` 注册表 + 3 个工具、`ChatService`(记忆+SSE)、`AgentChatController`、前端浮窗 | 站点级可对话助手（轻量 RAG） | 中（SSE/记忆） |
| **Phase 4（可选）** | `@RateLimit` 全局化、管理端"AI 调用统计"、更多工具（网页/天气） | 护栏完善、可观测 | 低 |

**建议优先级**：先做 Phase 1+2（投入小、体验提升明显、无需 key 即可演示），再视反馈做 Phase 3。

---

## 12. 测试策略（复用 §已建测试基建）

- `AgentClientTest`：用 Mockito mock `RestClient`/响应，验证请求体构造、OpenAI 协议解析、超时/错误转换。
- `AgentServiceTest`：注入 fake `AgentTool`，断言 ReAct 循环在"模型要求调工具→执行→二次返回终态"时正确收敛、且不超过 `max-iterations`。
- `ArticleAssistantServiceTest`：校验摘要/标签产出格式（mock 模式可直接断言确定性输出）。
- 前端：`sanitize.test.mjs` 同款 Node+jsdom 基建可复用，对 `api/agent.js` 的纯逻辑（如 SSE 文本拼接）补测试。

---

## 13. 风险与权衡

- **外部依赖可用性**：LLM 服务可能抖动 → 超时+降级+清晰报错。
- **成本**：对话开放需限流；默认关闭、按需开启。
- **内容合规**：AI 产出可能含不适内容 → 编辑类结果由用户确认后才落库（"应用"按钮即人是最后一道闸）；对话类可在 system prompt 加边界约束。
- **可解释性**：自写编排优于黑盒框架，契合项目"知识沉淀"定位。

---

## 14. 实施进度

### ✅ Phase 1 已完成（后端核心）
新增 `modules/agent` 包，零新增 Maven 依赖：
- `config/AgentProperties.java`：`@ConfigurationProperties(prefix="blog.agent")`，含 enabled/provider/base-url/api-key/model/mock 等，提供 `isRealReady()`/`isMockMode()`/`hasApiKey()`。
- `client/ChatMessage.java` + `client/AgentClient.java`：用 Boot 3.2 原生 `RestClient`（带连接/读取超时）调 OpenAI 兼容 `/chat/completions`，fastjson2 解析，错误统一转 `BizException`。
- `service/ArticleAssistantService(+Impl)`：摘要/标签/润色/翻译四能力，真实 LLM 与 mock 规则双路径；mock 用词典命中+英文高频抽标签、去 Markdown 取首段做摘要。
- `dto/AiAssistDTO.java`：`@NotBlank`+`@Size(max=8000)` 正文校验。
- `controller/AgentController.java`：`/api/v1/user/agent/{status,summary,tags,polish,translate}`，天然落入 `/api/v1/user/**` 鉴权，未改 SecurityConfig。
- 配置：`application.yml` 加 `blog.agent.*`（默认 enabled=false）；`application-dev.yml` 默认 `enabled=true, mock=true`，本地无 key 即可演示。
- 测试：`ArticleAssistantServiceImplTest`（8 例，护栏+mock+真实路径 prompt 构造/解析）。
- **验证**：`mvn -o compile` BUILD SUCCESS；`mvn test` 后端 22/22 通过（agent 8 + 既有 14）。

### ✅ Phase 2 已完成（前端编辑器集成）
- `blog-web/src/api/agent.js`：status/summary/tags/polish/translate 五个封装（走统一 axios）。
- `blog-web/src/views/PostEditor.vue`：文字帖子下新增"AI 写作助手"面板——生成摘要（填入摘要框）、建议标签（去重合并进标签）、润色全文（预览后确认应用）；含 mock 徽标、loading 互斥、正文非空前置校验。前端据 `status.enabled` 显隐入口。
- **验证**：`npm run build` ✓ built，无 lint 报错。

### ✅ Phase 3 已完成（Agent 对话 / 轻量 RAG）
新增后端「真·Agent」能力，零新增 Maven 依赖：
- `client/ChatMessage` 扩展：`assistantWithTools` / `tool` 工厂方法，支持 ReAct 工具消息；`ToolCall` 记录；`AgentClient` 新增 `complete(messages, tools)`（带工具定义、解析 `tool_calls`），`ChatCompletionResult` 记录。
- `tool/AgentTool` 接口 + `tool/AgentToolRegistry`（`@Component` 收集所有 `AgentTool` Bean，构建 OpenAI 工具定义、安全执行）。
- 三个内置工具（均 `@Component`，自动注册）：
  - `SearchArticlesTool`：按关键词搜已发布文章（调 `ArticleService.page`），返回标题/摘要/链接。
  - `GetArticleTool`：取单篇详情（调 `ArticleService.getDetail`），去 Markdown 取正文片段。
  - `GetSiteStatsTool`：站点概览（调 `ArticleService.overview`）。
- `service/AgentService`(+Impl)：标准 ReAct 循环（模型决定调工具→执行→回传→收敛，受 `max-iterations` 限制）。
- `service/ChatService`(+Impl)：多轮记忆（Redis，key=用户ID+会话ID，TTL=`conversation-ttl-minutes`，上限 20 轮）+ `SseEmitter` 逐段流式推送 + mock 规则对话（直接调工具，演示"会查资料的助手"）。
- `dto/ChatRequest`：message（@NotBlank+@Size 2000）+ conversationId。
- `controller/AgentChatController`：`POST /api/v1/agent/chat`（SSE，`text/event-stream`），事件格式 `meta/delta/done/error`。
- `SecurityConfig` 注入 `AgentProperties`，按 `public-chat` 条件鉴权（开启则访客可用，否则仅登录）；**未改既有 `/api/v1/user/**` 规则**。
- 配置：dev profile 新增 `public-chat: true`（mock 不烧钱，本地访客可直连对话）。
- 测试：`AgentServiceTest`（3 例：ReAct 收敛 / 超步数抛错 / 未就绪抛错）、`ChatServiceImplMockTest`（3 例：问候 / 统计 / 检索分支调用正确工具）。
- **验证**：`mvn -o compile` BUILD SUCCESS；`mvn test` 后端 **28/28 通过**（Agent 6 + 既有 22）；前端 `npm run build` ✓ built，无 lint 报错。

### ✅ Phase 4 已完成（护栏 / 可观测 / 工具可扩展）
承接此前"全局 rate-limit 未落地"的尾巴，补齐三块：
- **全局 `@RateLimit` 注解 + AOP 切面（新建 `common/ratelimit/`）**：
  - `RateLimitProperties`：首次把 `application.yml` 里长期"只配不读"的 `blog.rate-limit.{enabled,default-qps}` 接上（另补 `default-window`，默认 60s）；注解未显式指定 `limit/window` 时回落到默认值。
  - `RateLimit` 注解：`name`（逻辑名）、`by`（限流维度 `ip`/`user`/`ip-user`）、`limit`、`window`、`message`。未登录时 `user`/`ip-user` 自动回落为 IP，避免空指针。
  - `RateLimitAspect`：`@Around("@annotation(rateLimit)")`，基于 Redis 固定窗口（一次 INCR + 首次 EXPIRE），超限抛 `BizException.rateLimit`（HTTP 429）；**Redis 不可用时降级为放行**（只告警），限流组件本身不成为单点。
- **限流落地点**：
  - 站点对话 `AgentChatController.chat`：`@RateLimit(name="agent-chat", by="ip-user", limit=10, window=60)`——`public-chat=true` 开放访客时尤其需要这道护栏。
  - 写作助手 4 个接口（`summary/tags/polish/translate`）：`by="user", limit=30, window=60`。
  - **收掉历史缺口**：`EmailCodeServiceImpl.sendCode` 原来的手写 IP 限流块移除，改用 `@RateLimit(name="email-code", by="ip", limit=10, window=60)`，逻辑收敛到单一切面（仍是同一 `blog:rate:` 前缀）。
- **AI 调用统计（管理端可观测）**：
  - `AgentStatsService`(+Impl)：Redis 轻量计数（零新表）——累计 `total`、各能力 `cap:*`、模式 `mode:mock|real`、每日分桶 `day:{yyyy-MM-dd}`（TTL 120d）；写入走 try/catch 降级不影响主流程。
  - 埋点：`ArticleAssistantServiceImpl` 四个能力 + `ChatServiceImpl.chat` 各记一次（`record(capability, mock)`）。
  - `AgentAdminController`：`GET /api/v1/admin/agent/stats`（落入既有 `/api/v1/admin/**` 的 ADMIN 鉴权，无需额外配置）。
  - 管理端前端：`api/agent.js` + `views/agent/Stats.vue`（累计/今日/mock/真实 四卡 + 近 7 天趋势图 + 各能力分布条）+ 侧边栏"AI 统计"菜单（`MagicStick` 图标，路由 `/agent-stats`）。
- **更多工具（验证注册表可插拔）**：新增 `GetCurrentTimeTool`（无需外部依赖，返回当前日期/星期），`@Component` 自动注册；并在 mock 对话增加"时间类问题"分支调用它，证明 AgentToolRegistry 可随意扩展。
- **网页 / 天气工具已接入（免 API Key）**：在"配置驱动 + 条件注册"思路下新增两个外部工具，均 `@Component` 自动注册、受 `blog.agent.tools.{weather,web}.enabled` 门控（默认开启，便于离线关闭）：
  - `get_weather`：`WeatherTool`，基于 Open-Meteo（地理编码 + 预报，免密钥），返回城市当前天气（气温/体感/湿度/风速/天气状况/当日温度区间），WMO 天气码映射为中文。
  - `web_fetch`：`WebPageTool`，基于 JDK `HttpClient` 抓取网页并提取可读正文（去 HTML/脚本/样式、解实体、压空白、过长截断），带基础 SSRF 防护（拒绝非 http/https 协议及内网/环回/链路本地地址）。
  - 两者失败/离线时返回友好错误文本，由 `AgentToolRegistry.execute` 兜底，不中断 ReAct 循环。`ChatServiceImpl` 的 `SYSTEM_PROMPT` 也已提示模型"可查天气、可抓网页"，提升工具触发率。已端到端验证（Ollama qwen3:4b 真实调用：北京实时天气 + example.com 抓取均成功）。
- **测试**：新增 `RateLimitAspectTest`(6)、`AgentStatsServiceImplTest`(2)，并同步更新 `ChatServiceImplMockTest`(新增时间分支，构造参数补 agentStats)、`EmailCodeServiceImplTest`(IP 限流断言移交切面)、`ArticleAssistantServiceImplTest`(构造补 agentStats)。
- **验证**：`mvn -o compile` SUCCESS；`mvn test` 后端 **37/37 通过**（Phase 4 当时；后续追加 Ollama 真实通路与网页/天气工具后，当前后端测试 **53/53 通过**）；`blog-admin` `npm run build` ✓ built 无报错。
- **部署提醒**：改了 Java 需 `mvn clean package -DskipTests` 重打包重启后端；管理端统计页需管理员登录访问。

### 🔧 Phase 4 追加：限流按用户配额细化（纯内部改造，无需外部依赖）
在 Phase 4 的全局 `@RateLimit` 之上做"按用户配额细化"，让不同身份拿到不同配额，而非全员共用一个固定值：
- **`RateLimitProperties` 扩展**（仍是 `blog.rate-limit.*` 命名空间）：
  - `admin-unlimited`（默认 true）：管理员（role=1）免限流——可信内部人员不占公共配额。
  - `anonymous-limit`（默认 0=沿用注解）：未登录访客的兜底上限；开放 `public-chat` 时把匿名对话频率压到比登录用户更低。
  - `role-quota`（Map<Integer,QuotaConfig>）：按角色覆盖配额，`limit`/`window`/`unlimited`；命中即覆盖注解默认值（0 回落注解/默认）。
- **`RateLimitAspect.resolveQuota(...)`**（包级可见，便于测试）：解析顺序——
  1. 纯 `ip` 维度（如 `email-code` 发验证码）不做按用户细化，保持原逻辑；
  2. 管理员且 `admin-unlimited` → 免限流；
  3. 命中 `role-quota` 角色覆盖 → 用该角色 limit/window（0 回落）；
  4. 未登录且配了 `anonymous-limit` → 用更紧的兜底；
  5. 其余 → 注解值或全局默认。
  - 免限流时切面直接 `proceed()`，不再触碰 Redis。
- **配置（application.yml）**：`admin-unlimited: true`、`anonymous-limit: 5`、普通用户(role=2) 配额 `limit:50, window:60`（比默认/匿名更宽松，演示按角色分层）。
- **测试**：`RateLimitAspectTest` 由 5 例扩到 13 例，覆盖管理员免限流、角色覆盖(含 0 回落)、匿名兜底、纯 IP 维度忽略用户配额、默认分支、免限流放行(不碰 Redis)。`mvn -o test` 后端 **44/44 通过**。
- **注意**：纯 IP 维度的接口（如 `EmailCodeServiceImpl.sendCode`）不受按用户配额影响，IP 限流继续面向匿名滥用防护，符合预期。

### 🚀 接真实大模型（provider 驱动默认值 + 真实通路测试）
真实调用链路此前已成型（`AgentClient` 走 OpenAI 兼容 `/chat/completions`、`AgentServiceImpl` 做 ReAct、`ArticleAssistantServiceImpl`/`ChatServiceImpl` 在 `mock=false` 时走真实），本次补齐两处落地缺口：
- **`provider` 不再只是"日志/展示"，而是驱动默认 base-url / model**：`AgentProperties` 新增 `resolveBaseUrl()`/`resolveModel()`，内置 `openai/deepseek/qwen/kimi/ollama` 的默认地址与模型；`application.yml` 的 `base-url`/`model` 默认值改为留空，显式配置优先、否则按 `provider` 回填。因此接常见厂商通常**只需配 `BLOG_AGENT_PROVIDER` + `BLOG_AGENT_API_KEY`** 即可，不用再手填 base-url。
  - `custom` 厂商：仍需自行给 `BLOG_AGENT_BASE_URL` / `BLOG_AGENT_MODEL`。
- **真实通路端到端测试**：新增 `AgentClientRealCallTest`，用 JDK 内置 `HttpServer` 在本地 stub 一个 OpenAI 兼容端点，验证 `chat()` 解析 content、`complete()` 解析 `tool_calls`（ReAct 结构）、以及"未就绪抛 503/500"。之前真实路径零测试，现在有了真实 HTTP 调用的覆盖。
- **切换方式（环境变量，禁止硬编码）**：
  ```bash
  # 以 DeepSeek 为例
  export BLOG_AGENT_ENABLED=true
  export BLOG_AGENT_MOCK=false
  export BLOG_AGENT_PROVIDER=deepseek
  export BLOG_AGENT_API_KEY=sk-你的真实key
  # 可选：export BLOG_AGENT_BASE_URL=...   export BLOG_AGENT_MODEL=...
  ```
  - 不配 `api-key` 时，真实接口会返回 503/500"未配置 API Key"，不会静默失败。
- **关于流式**：当前站点对话的"打字机效果"是把模型最终完整回复按字符切片推送（模拟流式），并非逐 token 真流式（需解析服务商 SSE）。真实模型已正常返回，若要真流式可作为下一步增强。
- **Ollama 本地部署（免 API Key）**：`provider=ollama` 时默认 `base-url=http://localhost:11434/v1`、默认模型 `qwen3:4b`（见 `PROVIDER_DEFAULTS`；本项目已实测该模型）。关键点——**本地 Ollama 通常不需要 API Key**，因此 `AgentProperties.isRealReady()` 对 Ollama 放宽了要求（启用且非 mock 即就绪，不再卡在"缺 key"的 503），`AgentClient` 在 `apiKey` 为空时也不会发送空的 `Authorization` 头，避免干扰本地服务。.env 示例（注意**无需** `BLOG_AGENT_API_KEY`）：
  ```bash
  export BLOG_AGENT_ENABLED=true
  export BLOG_AGENT_MOCK=false
  export BLOG_AGENT_PROVIDER=ollama
  # 可选覆盖：export BLOG_AGENT_BASE_URL=http://localhost:11434/v1
  #          export BLOG_AGENT_MODEL=qwen3:4b   # 必须是你本地 `ollama list` 里已拉取的模型
  ```
  - 模型名需与本地一致：`ollama pull qwen3:4b` 后，用 `BLOG_AGENT_MODEL` 指定；默认 `qwen3:4b` 若本地未拉取会报模型不存在。
  - 端口：默认 `11434`，若 `ollama serve` 改了端口，用 `BLOG_AGENT_BASE_URL` 覆盖。
  - **已实测验证（本地 Ollama + qwen3:4b）**：① 直接打 OpenAI 兼容 `/v1/chat/completions`，对话正常返回 `content`（"你好！我是通义千问3…"）；② 带 `tools` 时返回 `tool_calls`（函数 `search_articles`、参数 `{"keyword":"Redis"}`、`finish_reason=tool_calls`），证明 **ReAct 工具检索在 qwen3:4b 上可用**（qwen3 原生支持 function calling，无需担心 tool_calls 不稳）。qwen3 附带的 `reasoning` 思考字段被 `AgentClient` 忽略，不影响解析。
  - **后端 HTTP 接口亦已端到端验证通过**：以 admin（admin/123456）登录后，`POST /api/v1/agent/chat`（SSE 流式）返回 qwen3:4b 真实中文回复；`GET /api/v1/user/agent/status` 显示 `enabled=true, mock=false, model=qwen3:4b`（其中 `model` 字段已修复为用 `resolveModel()` 暴露实际生效模型）。完整链路 **后端 → AgentClient → 本地 Ollama(qwen3:4b)** 已跑通。
- **验证**：`mvn -o test` 后端 **53/53 通过**（含新增 `AgentClientRealCallTest` 4 例、`AgentToolsTest` 5 例——天气/网页工具的元数据与边界分支）。

### 🏁 实施路线已全部完成
Phase 1→4 均交付：编辑辅助、编辑器集成、可对话 Agent（ReAct+轻量 RAG）、全局限流 + 调用统计 + 工具可扩展 + 接真实大模型（provider 默认值 + 真实通路测试）+ 网页/天气外部工具（免 Key）。后续可选项：限流维度按用户个体配额、站点对话逐 token 真流式。

### 部署提醒
- 改了 Java 源码：需 `mvn clean package -DskipTests` 重新打包并重启后端才生效。
- 接真实模型：设 `BLOG_AGENT_MOCK=false` + `BLOG_AGENT_API_KEY=xxx`（可选 `BLOG_AGENT_BASE_URL`/`BLOG_AGENT_MODEL` 切换服务商）。
