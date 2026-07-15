package com.blog.common.ratelimit;

/**
 * 解析后的实际生效配额。
 *
 * <p>{@link RateLimitAspect#resolveQuota(RateLimit)} 根据管理员免限流 / 角色覆盖 /
 * 匿名访客兜底等规则算出本次请求应使用哪个 limit 与 window；{@link #unlimited()} 为
 * true 时切面直接放行、不再触碰 Redis。</p>
 */
public record RateQuota(int limit, int window, boolean unlimited) {

    /** 免限流标记。 */
    public static final RateQuota UNLIMITED = new RateQuota(0, 0, true);
}
