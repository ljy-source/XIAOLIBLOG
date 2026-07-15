package com.blog.common.ratelimit;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 全局限流配置，绑定 {@code blog.rate-limit.*}。
 *
 * <p>此前 {@code application.yml} 里只有 {@code blog.rate-limit} 配置键、却没有对应
 * 的读取类——本类把它接上，作为 {@link RateLimit} 注解的默认值来源（未显式指定
 * limit/window 时回落到此处的 default-qps / default-window）。</p>
 *
 * <p>Phase 4 之后的"按用户配额细化"在此扩展：{@code admin-unlimited}（管理员免限流）、
 * {@code anonymous-limit}（未登录访客兜底上限）、{@code role-quota}（按角色覆盖配额）。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "blog.rate-limit")
public class RateLimitProperties {

    /** 总开关：false 时所有 @RateLimit 不生效（相当于降级为不限流）。 */
    private boolean enabled = true;

    /** 默认每秒允许请求数（固定窗口计数上限）。注解未指定 limit 时使用。 */
    private int defaultQps = 100;

    /** 默认窗口时长（秒）。注解未指定 window 时使用。 */
    private int defaultWindow = 60;

    /** 管理员（role=1）是否免限流。默认 true——管理员属可信内部人员，不占公共配额。 */
    private boolean adminUnlimited = true;

    /**
     * 未登录访客的窗口计数上限；>0 时覆盖注解默认值。用于放开访客护栏的同时仍留一道兜底
     * （例如开放 {@code public-chat} 时，把匿名对话频率压到比登录用户更低）。默认 0=沿用注解。
     */
    private int anonymousLimit = 0;

    /**
     * 按角色覆盖配额：{@code role -> {limit, window, unlimited}}。命中时覆盖注解（及其默认值）。
     * 这是"限流按用户配额细化"的核心——不同角色可拿到不同配额，而非全员共用一个固定值。
     */
    private Map<Integer, QuotaConfig> roleQuota = new HashMap<>();

    /** 单角色配额覆盖配置。 */
    @Data
    public static class QuotaConfig {
        /** 该角色窗口计数上限；0 = 沿用注解（或全局默认）。 */
        private int limit = 0;
        /** 该角色窗口时长（秒）；0 = 沿用注解（或全局默认）。 */
        private int window = 0;
        /** 该角色是否完全免限流。 */
        private boolean unlimited = false;
    }
}
