package com.blog.modules.agent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * AI Agent 模块配置。
 *
 * <p>沿用 {@code blog.*} 命名空间。密钥必须通过环境变量
 * {@code BLOG_AGENT_API_KEY} 注入，禁止硬编码（与 blog.jwt.secret 一致）。</p>
 *
 * <p>接入真实大模型时，{@code provider} 会驱动 base-url / model 的默认值
 * （见 {@link #resolveBaseUrl()} / {@link #resolveModel()}）：通常只需配置服务商 + API Key，
 * 无需再手动填 base-url / model。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "blog.agent")
public class AgentProperties {

    /** 总开关：为 false 时所有 AI 接口返回 503 友好提示，不影响应用启动。 */
    private boolean enabled = false;

    /**
     * 服务商标识：openai | deepseek | qwen | kimi | ollama | custom。
     * 同时驱动 base-url / model 默认值（custom 需自行配置 base-url / model）。
     */
    private String provider = "openai";

    /** OpenAI 兼容服务的 base-url，需包含 /v1 之类前缀。留空则由 {@code provider} 决定默认值。 */
    private String baseUrl = "";

    /** API Key，通过环境变量 BLOG_AGENT_API_KEY 注入。 */
    private String apiKey = "";

    /** 模型名。留空则由 {@code provider} 决定默认值。 */
    private String model = "";

    /** 采样温度。 */
    private double temperature = 0.7;

    /** 单次回复最大 token 数。 */
    private int maxTokens = 1024;

    /** HTTP 超时（秒）。 */
    private int timeoutSeconds = 30;

    /** Agent ReAct 循环最大轮次，防失控。 */
    private int maxIterations = 5;

    /** 对话记忆在 Redis 的 TTL（分钟）。 */
    private int conversationTtlMinutes = 30;

    /** 站点对话是否对访客开放（true 时需配合限流）。 */
    private boolean publicChat = false;

    /**
     * 本地演示模式：无需 API Key，用规则生成结果（摘要取首段、标签抽高频词等），
     * 便于开发/评审在没有 LLM key 的环境下端到端跑通。
     */
    private boolean mock = false;

    /** 是否配置了可用的 API Key。 */
    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }

    /** 是否处于 mock（本地演示）模式。 */
    public boolean isMockMode() {
        return enabled && mock;
    }

    /** 是否本地部署型 provider（如 Ollama），这类通常无需 API Key。 */
    public boolean isLocalProvider() {
        return "ollama".equalsIgnoreCase(provider);
    }

    /** 该 provider 是否要求 API Key 才就绪（Ollama 等本地部署免 key）。 */
    public boolean requiresApiKey() {
        return !isLocalProvider();
    }

    /** 真实调用 LLM 是否就绪：已启用且非 mock；云端厂商还需 API Key，本地 Ollama 免 key。 */
    public boolean isRealReady() {
        if (!enabled || mock) {
            return false;
        }
        return isLocalProvider() || hasApiKey();
    }

    /**
     * 各服务商的默认 base-url 与模型。当用户未显式配置 base-url / model 时，
     * 由 {@link #resolveBaseUrl()} / {@link #resolveModel()} 按 {@code provider} 回填，
     * 这样"接入真实大模型"通常只需配置服务商 + API Key 即可。
     */
    private static final Map<String, String[]> PROVIDER_DEFAULTS = Map.of(
            "openai", new String[]{"https://api.openai.com/v1", "gpt-4o-mini"},
            "deepseek", new String[]{"https://api.deepseek.com/v1", "deepseek-chat"},
            "qwen", new String[]{"https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-plus"},
            "kimi", new String[]{"https://api.moonshot.cn/v1", "moonshot-v1-8k"},
            "ollama", new String[]{"http://localhost:11434/v1", "qwen3:4b"}
    );

    /** 解析实际使用的 base-url：显式配置优先，否则按 provider 取默认值。 */
    public String resolveBaseUrl() {
        String[] d = providerDefaults();
        if (d != null && (baseUrl == null || baseUrl.isBlank())) {
            return d[0];
        }
        return baseUrl;
    }

    /** 解析实际使用的模型名：显式配置优先，否则按 provider 取默认值。 */
    public String resolveModel() {
        String[] d = providerDefaults();
        if (d != null && (model == null || model.isBlank())) {
            return d[1];
        }
        return model;
    }

    private String[] providerDefaults() {
        return provider == null ? null : PROVIDER_DEFAULTS.get(provider.toLowerCase());
    }
}
