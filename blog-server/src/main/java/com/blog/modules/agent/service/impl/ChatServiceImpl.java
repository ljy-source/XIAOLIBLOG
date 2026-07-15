package com.blog.modules.agent.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.blog.common.exception.BizException;
import com.blog.modules.agent.client.ChatMessage;
import com.blog.modules.agent.config.AgentProperties;
import com.blog.modules.agent.service.AgentService;
import com.blog.modules.agent.service.AgentStatsService;
import com.blog.modules.agent.service.ChatService;
import com.blog.modules.agent.tool.AgentToolRegistry;
import com.blog.modules.site.service.SiteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * 对话服务实现：
 * <ul>
 *   <li>多轮记忆：每次会话的 user/assistant 消息存入 Redis（按 userId + conversationId 隔离），带 TTL；</li>
 *   <li>答案生成：真实模式走 {@link AgentService} 的 ReAct 循环；mock 模式用规则直接调用工具，演示"会查资料的助手"；</li>
 *   <li>流式推送：结果通过 {@link SseEmitter} 逐段推送给前端。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final AgentProperties props;
    private final AgentService agentService;
    private final AgentToolRegistry toolRegistry;
    private final AgentStatsService agentStats;
    private final StringRedisTemplate redisTemplate;
    private final SiteService siteService;

    /**
     * 动态构建 system prompt，注入站点基本信息（站名/联系方式等），
     * 让 AI 能回答"联系方式是什么""这是什么站"这类问题。
     */
    private String buildSystemPrompt() {
        Map<String, String> cfg = siteService.getConfigMap();
        String siteName = cfg.getOrDefault("siteName", "小李日记");
        String email = cfg.getOrDefault("email", "");
        String github = cfg.getOrDefault("github", "");

        StringBuilder sb = new StringBuilder();
        sb.append("你是「").append(siteName).append("」博客站点的 AI 助手。");
        sb.append("你可以借助工具来回答：搜索文章、查看文章详情、查询站点统计、查询城市天气、抓取网页正文。");
        sb.append("优先用工具获取真实信息，再据此作答，不要编造。");
        sb.append("回答要简洁、友好、用中文。");

        // 站点基本信息（让 AI 无需工具即可回答）
        if (!siteName.isBlank()) {
            sb.append("\n\n【站点基本信息】\n");
            sb.append("- 站点名称：").append(siteName);
            if (!email.isBlank()) {
                sb.append("\n- 联系邮箱：").append(email);
            }
            if (!github.isBlank()) {
                sb.append("\n- GitHub：").append(github);
            }
            sb.append("\n- 用户可通过管理后台或留言功能联系站长。");
        }

        sb.append("\n当没有相关文章或无法获取外部信息时，如实告知，并引导用户换关键词或询问站点概况。");
        return sb.toString();
    }

    private static final String REDIS_PREFIX = "blog:agent:conv:";
    private static final int MAX_HISTORY = 20;

    @Override
    public SseEmitter chat(String message, String conversationId, Long userId) {
        if (!props.isEnabled()) {
            throw new BizException(503, "AI 对话当前未启用");
        }
        if (message == null || message.isBlank()) {
            throw new BizException(400, "消息内容不能为空");
        }
        // 埋点：每次对话请求计入统计（mock / 真实按当前配置区分）
        agentStats.record("chat", props.isMockMode());
        String convId = (conversationId == null || conversationId.isBlank())
                ? UUID.randomUUID().toString()
                : conversationId;
        // 登录用户按 userId 隔离记忆；访客仅按 conversationId
        String memKey = userId != null
                ? (REDIS_PREFIX + userId + ":" + convId)
                : (REDIS_PREFIX + convId);

        SseEmitter emitter = new SseEmitter(180_000L);
        emitter.onTimeout(() -> completeWithError(emitter, "响应超时，请重试"));
        emitter.onError(t -> emitter.complete());

        CompletableFuture.runAsync(() -> {
            try {
                List<ChatMessage> history = loadHistory(memKey);
                List<ChatMessage> messages = new ArrayList<>();
                messages.add(ChatMessage.system(buildSystemPrompt()));
                messages.addAll(history);
                messages.add(ChatMessage.user(message));

                String answer = props.isMockMode()
                        ? mockAnswer(message)
                        : agentService.run(messages);

                saveHistory(memKey, message, answer);

                emitter.send(SseEmitter.event().data(meta(convId)));
                streamText(emitter, answer);
                emitter.complete();
            } catch (BizException be) {
                completeWithError(emitter, be.getMessage());
            } catch (Exception e) {
                log.error("AI 对话异常: {}", e.getMessage());
                completeWithError(emitter, "AI 对话出错，请稍后重试");
            }
        });

        return emitter;
    }

    // ---------------- 多轮记忆（Redis） ----------------

    private List<ChatMessage> loadHistory(String key) {
        String raw = redisTemplate.opsForValue().get(key);
        if (raw == null || raw.isBlank()) {
            return new ArrayList<>();
        }
        try {
            JSONArray arr = JSON.parseArray(raw);
            List<ChatMessage> list = new ArrayList<>();
            for (int i = 0; i < arr.size(); i++) {
                JSONObject o = arr.getJSONObject(i);
                ChatMessage m = new ChatMessage();
                m.setRole(o.getString("role"));
                m.setContent(o.getString("content"));
                list.add(m);
            }
            return list;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private void saveHistory(String key, String userMsg, String assistantMsg) {
        List<ChatMessage> hist = loadHistory(key);
        hist.add(ChatMessage.user(userMsg));
        hist.add(ChatMessage.assistant(assistantMsg));
        if (hist.size() > MAX_HISTORY) {
            hist = new ArrayList<>(hist.subList(hist.size() - MAX_HISTORY, hist.size()));
        }
        JSONArray arr = new JSONArray();
        for (ChatMessage m : hist) {
            JSONObject o = new JSONObject();
            o.put("role", m.getRole());
            o.put("content", m.getContent());
            arr.add(o);
        }
        redisTemplate.opsForValue().set(key, arr.toJSONString(),
                Duration.ofMinutes(props.getConversationTtlMinutes()));
    }

    // ---------------- SSE 推送 ----------------

    private void streamText(SseEmitter emitter, String text) throws IOException {
        if (text == null || text.isBlank()) {
            emitter.send(SseEmitter.event().data(delta("")) );
            return;
        }
        int i = 0;
        int n = text.length();
        while (i < n) {
            int end = Math.min(n, i + 3);
            emitter.send(SseEmitter.event().data(delta(text.substring(i, end))));
            i = end;
            try {
                Thread.sleep(18);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        emitter.send(SseEmitter.event().data(done()));
    }

    private void completeWithError(SseEmitter emitter, String msg) {
        try {
            emitter.send(SseEmitter.event().data(error(msg)));
        } catch (IOException ignored) {
            // 客户端已断开，忽略
        } finally {
            emitter.complete();
        }
    }

    private Map<String, Object> meta(String convId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "meta");
        m.put("conversationId", convId);
        return m;
    }

    private Map<String, Object> delta(String content) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "delta");
        m.put("content", content);
        return m;
    }

    private Map<String, Object> done() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "done");
        return m;
    }

    private Map<String, Object> error(String msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "error");
        m.put("message", msg);
        return m;
    }

    // ---------------- mock 规则对话 ----------------

    /**
     * 本地演示模式的对话：直接调用工具（基于真实站点数据），让访客在无 API Key 时也能体验"会检索的助手"。
     */
    private String mockAnswer(String message) {
        String msg = message.trim();
        if (isGreeting(msg)) {
            return "你好呀～我是这个博客的 AI 助手。你可以问我站点里写过哪些文章、某篇文章讲了什么，"
                    + "或者站点概况（比如「你有多少篇文章」）。试试看吧！";
        }
        if (mentionsTime(msg)) {
            String obs = toolRegistry.execute("get_current_time", Map.of());
            return "（本地演示模式）" + obs;
        }
        if (mentionsStats(msg)) {
            String obs = toolRegistry.execute("get_site_stats", Map.of());
            return "（本地演示模式·基于真实站点数据）\n" + obs + "\n\n你可以继续问我某篇文章的细节哦。";
        }
        String keyword = extractKeyword(msg);
        String obs = toolRegistry.execute("search_articles", Map.of("keyword", keyword));
        if (obs.startsWith("没有找到")) {
            return "（本地演示模式）" + obs + "\n\n你可以换个关键词，或问我站点概况（比如「你有多少篇文章」）。";
        }
        return "（本地演示模式·我帮你检索了站点内容）\n" + obs
                + "\n\n以上是与你问题可能相关的文章，点击链接即可阅读全文。";
    }

    private boolean isGreeting(String m) {
        String lower = m.toLowerCase();
        return lower.matches(".*(你好|您好|hi|hello|在吗|在不在).*");
    }

    private boolean mentionsStats(String m) {
        return m.matches(".*(多少|统计|概览|概况|文章数|几篇|站点|博客).*");
    }

    private boolean mentionsTime(String m) {
        return m.matches(".*(时间|日期|几号|今天|现在|星期|周几|几点|几点了).*");
    }

    /** 从自然语言问题中抽取检索关键词（去除标点与常见疑问词）。 */
    private String extractKeyword(String m) {
        String s = m.replaceAll("[?？!！。.，,;；:：\"'「」『』()（）\\[\\]【】<>《》\\n\\r\\t]+", " ")
                .replaceAll("(你们|你|我|咱们|请问|有没有|写过|关于|讲|了|的|是什么|怎么|如何|哪篇|那篇|这篇|一篇|有|吗|呢|啊|呀|吧|该|这个|那个)", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return s.isBlank() ? m.trim() : s;
    }
}
