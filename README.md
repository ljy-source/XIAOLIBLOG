# 墨语博客（Moyu Blog）

一个前后端分离的个人博客系统，包含 Spring Boot 后端、Vue 3 用户端与管理端，并内置 AI 助手、评论审核、通知中心、关注系统与暗色模式。

> 用户端站点名「小李日记」，管理端名为「墨语博客 · 管理后台」。

## ✨ 功能特性

- **内容创作**：Markdown 编辑与渲染、分类 / 标签 / 归档、全文搜索（关键词 + 分类 + 标签 + 时间范围多维过滤）、草稿自动保存。
- **互动社区**：评论（审核 + XSS 消毒 + 限流）、点赞、收藏、关注 / 粉丝、作者主页。
- **通知中心**：评论 / 点赞 / 关注 / 取消等行为的实时通知，支持已读与删除。
- **安全基线**：Spring Security + JWT（HttpOnly Cookie + Redis 刷新令牌吊销）、文件上传「扩展名 + 魔数 + 大小 + UUID 重命名」四重校验、全局 `@RateLimit` 限流、异常不向客户端泄露堆栈。
- **AI 助手**：可插拔多模型（OpenAI / DeepSeek / Qwen / Ollama 等）+ 外部工具（天气、网页抓取，含 SSRF 防护）。
- **体验细节**：暗色模式、音乐播放器、响应式布局、TOC 与相关推荐。

## 🛠 技术栈

### 后端（`blog-server`）

| 类别 | 选型 |
| --- | --- |
| 语言 / 框架 | Java 21 · Spring Boot 3.2.5 |
| 持久层 | MyBatis-Plus 3.5.8 · Flyway（数据库版本迁移） |
| 数据库 / 缓存 | MySQL（mysql-connector-j）· Redis（spring-boot-starter-data-redis） |
| 安全 | Spring Security · JJWT 0.12.5 |
| 文档 | SpringDoc OpenAPI 2.3.0 · Knife4j 4.4.0 |
| 其他 | 邮件（spring-boot-starter-mail）、健康检查（Actuator）、CommonMark + Jsoup（Markdown 与消毒）、Hutool、Fastjson2 |

### 前端

| 应用 | 端口 | 选型 |
| --- | --- | --- |
| `blog-web`（用户端） | 5174 | Vue 3.4 + Vite 5 + Element Plus + Pinia + Vue Router + axios + marked + DOMPurify + highlight.js |
| `blog-admin`（管理端） | 5175 | 同上 + ECharts + md-editor-v3 |

## 📁 目录结构

```
blog/
├── blog-server/        # Spring Boot 后端（端口 8080）
├── blog-web/           # 用户端前端 Vue3（端口 5174）
├── blog-admin/         # 管理端前端 Vue3（端口 5175）
├── shared/             # 前后端共享 API 定义
├── sql/                # 示例数据 / 迁移参考脚本
├── deploy/             # Dockerfile / Nginx / systemd / 备份脚本
├── docker-compose.yml  # 本地与生产编排（mysql/redis/server/nginx 内网隔离）
├── docs/               # 部署手册、Agent 设计文档
└── README.md
```

## 🚀 快速开始（开发环境）

### 前置依赖

- JDK 21
- Node.js 18+（Vite 5）
- 本地运行的 MySQL 8 与 Redis（dev 默认 `127.0.0.1:3306` / `localhost:6379`）

### 启动后端

```bash
cd blog-server
mvn clean package -DskipTests
java -jar target/blog-server.jar --spring.profiles.active=dev
```

- API 根地址：<http://localhost:8080>
- 接口文档（仅 dev 开启）：Swagger UI `/swagger-ui.html`、Knife4j `/doc.html`

### 启动前端

```bash
cd blog-web  && npm install && npm run dev   # 用户端  http://localhost:5174
cd blog-admin && npm install && npm run dev  # 管理端  http://localhost:5175
```

> 默认管理员账号 `admin / 123456`，**生产环境务必立即改密**。

## 🐳 生产部署

推荐使用 `docker-compose.yml` 一键编排（mysql / redis / server / nginx，仅内网互通）。详细说明见 **[docs/部署手册与环境变量.md](docs/部署手册与环境变量.md)**，其中包含：

- 端口与访问入口
- 完整环境变量清单（全部通过环境变量注入，**不硬编码任何密钥**）
- Flyway 迁移策略
- 生产安全自检清单（JWT 强密钥、Redis 密码、HTTPS、CORS 白名单、上传持久化等）

AI 助手模块的设计与配置见 **[docs/agent模块设计方案.md](docs/agent模块设计方案.md)**。

## ⚙️ 关键配置

所有敏感配置均通过环境变量注入。最重要的几项：

| 变量 | 说明 |
| --- | --- |
| `BLOG_JWT_SECRET` | JWT 签名密钥，生产必填 ≥32 字符 |
| `MYSQL_PASSWORD` | 数据库密码 |
| `REDIS_PASSWORD` | Redis 密码，生产必填（空则拒绝启动） |
| `BLOG_CORS_ORIGINS` | 生产前端域名，逗号分隔（空则拒绝启动） |
| `BLOG_AGENT_*` | AI 助手开关、provider、API Key、工具开关等 |

完整清单与默认值见部署手册。

## 📝 说明

- 本仓库仅包含源码与项目级文档；用户上传内容、运行日志、数据库转储、本地密钥等均已通过 `.gitignore` 排除。
- 许可证：默认保留所有权利，如需商用或二次开发请先联系作者。
