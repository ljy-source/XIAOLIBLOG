package com.blog.common.ratelimit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 方法级限流注解（基于 Redis 固定窗口）。
 *
 * <p>用法示例：
 * <pre>
 *   &#64;RateLimit(name = "agent-chat", by = "ip-user", limit = 10, window = 60)
 *   public SseEmitter chat(...) { ... }
 * </pre>
 *
 * <p>由 {@link RateLimitAspect} 拦截：窗口内请求数超过 {@code limit} 即抛出
 * {@link com.blog.common.exception.BizException#rateLimit(String)}（HTTP 429）。</p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /**
     * 限流逻辑名（用于 Redis key 与日志）。为空时回落为 {@code 类名#方法名}。
     */
    String name() default "";

    /**
     * 限流维度：
     * <ul>
     *   <li>{@code "ip"} —— 仅按客户端 IP；</li>
     *   <li>{@code "user"} —— 按登录用户（未登录时回落为 IP）；</li>
     *   <li>{@code "ip-user"} —— 同时绑定 IP 与用户（未登录时仅 IP）。</li>
     * </ul>
     */
    String by() default "ip";

    /**
     * 窗口内最大请求数。0 表示使用 {@code RateLimitProperties.defaultQps}。
     */
    int limit() default 0;

    /**
     * 窗口时长（秒）。0 表示使用 {@code RateLimitProperties.defaultWindow}。
     */
    int window() default 0;

    /**
     * 超限提示文案。
     */
    String message() default "请求过于频繁，请稍后再试";
}
