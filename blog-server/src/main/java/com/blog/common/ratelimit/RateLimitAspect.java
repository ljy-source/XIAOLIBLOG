package com.blog.common.ratelimit;

import com.blog.common.constant.CommonConstants;
import com.blog.common.exception.BizException;
import com.blog.security.SecurityUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;

/**
 * {@link RateLimit} 注解的拦截器：基于 Redis 的固定窗口限流。
 *
 * <p>设计取舍：固定窗口（而非滑动窗口/令牌桶）足以覆盖博客这类低频场景，
 * 实现简单、无时钟依赖、Redis 仅一次 INCR + 一次 EXPIRE。Redis 不可用时
 * <b>降级为放行</b>（只告警），避免限流组件自身成为单点故障。</p>
 *
 * <p>配额解析（{@link #resolveQuota(RateLimit)}）支持"按用户配额细化"：
 * 管理员可免限流、不同角色可配不同配额、未登录访客有更紧的兜底上限；
 * 纯 IP 维度（如发验证码）保持原逻辑、不参与按用户细化。</p>
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    private final StringRedisTemplate redisTemplate;
    private final RateLimitProperties props;

    @Around("@annotation(rateLimit)")
    public Object around(ProceedingJoinPoint pjp, RateLimit rateLimit) throws Throwable {
        if (!props.isEnabled()) {
            return pjp.proceed();
        }
        // 解析当前用户的生效配额（已含管理员免限流 / 角色覆盖 / 匿名访客兜底）
        RateQuota quota = resolveQuota(rateLimit);
        if (quota.unlimited()) {
            return pjp.proceed();
        }
        String key = buildKey(pjp, rateLimit);
        try {
            if (!tryAcquire(key, quota.limit(), quota.window())) {
                log.warn("限流触发: key={}, limit={}", key, quota.limit());
                throw BizException.rateLimit(rateLimit.message());
            }
        } catch (BizException be) {
            throw be;
        } catch (Exception e) {
            // Redis 异常时降级放行，避免限流组件拖垮业务
            log.error("限流统计异常, 降级为放行: {}", e.getMessage());
        }
        return pjp.proceed();
    }

    /**
     * 解析某次请求的实际生效配额：
     * <ol>
     *   <li>纯 {@code ip} 维度不做按用户细化（IP 限流本就面向匿名滥用防护）；</li>
     *   <li>管理员（role=1）且开启 {@code admin-unlimited} → 免限流；</li>
     *   <li>命中 {@code role-quota} 角色覆盖 → 使用该角色的 limit/window（0 回落注解/默认）；</li>
     *   <li>未登录访客且配置了 {@code anonymous-limit} → 使用更紧的兜底上限；</li>
     *   <li>其余 → 注解值或全局默认值。</li>
     * </ol>
     * 包级可见，便于单元测试。
     */
    RateQuota resolveQuota(RateLimit rl) {
        int baseLimit = rl.limit() > 0 ? rl.limit() : props.getDefaultQps();
        int baseWindow = rl.window() > 0 ? rl.window() : props.getDefaultWindow();

        // 1) 纯 IP 维度：不做按用户配额细化
        if ("ip".equals(rl.by())) {
            return new RateQuota(baseLimit, baseWindow, false);
        }

        boolean authenticated = SecurityUtil.isAuthenticated();
        Integer role = authenticated ? safeRole() : null;

        // 2) 管理员免限流
        if (authenticated && props.isAdminUnlimited() && role != null
                && role == CommonConstants.Role.ADMIN) {
            return RateQuota.UNLIMITED;
        }
        // 3) 角色配额覆盖
        if (authenticated && role != null && props.getRoleQuota() != null) {
            RateLimitProperties.QuotaConfig qc = props.getRoleQuota().get(role);
            if (qc != null) {
                if (qc.isUnlimited()) {
                    return RateQuota.UNLIMITED;
                }
                int limit = qc.getLimit() > 0 ? qc.getLimit() : baseLimit;
                int window = qc.getWindow() > 0 ? qc.getWindow() : baseWindow;
                return new RateQuota(limit, window, false);
            }
        }
        // 4) 未登录访客兜底
        if (!authenticated && props.getAnonymousLimit() > 0) {
            return new RateQuota(props.getAnonymousLimit(), baseWindow, false);
        }
        // 5) 默认
        return new RateQuota(baseLimit, baseWindow, false);
    }

    private Integer safeRole() {
        try {
            return SecurityUtil.getCurrentRole();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 固定窗口计数：窗口内首次请求设置过期时间，超过上限返回 false。
     * 包级可见，便于单元测试（mock RedisTemplate 即可）。
     */
    boolean tryAcquire(String key, int limit, int window) {
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, Duration.ofSeconds(window));
        }
        return count == null || count <= limit;
    }

    /** 构造 Redis key：blog:rate:anno:{name}:{by维度}。 */
    String buildKey(ProceedingJoinPoint pjp, RateLimit rl) {
        String name = rl.name().isBlank()
                ? (pjp.getSignature().getDeclaringType().getSimpleName() + "#" + pjp.getSignature().getName())
                : rl.name();
        String ip = getClientIp();
        Long uid = currentUserIdSafe();
        String idPart = uid != null ? ("u" + uid) : ("ip" + (ip == null ? "unknown" : ip));
        String byPart;
        switch (rl.by()) {
            case "user":
                byPart = idPart;
                break;
            case "ip-user":
                byPart = (ip == null ? "ip?" : ip) + ":" + idPart;
                break;
            default:
                byPart = "ip:" + (ip == null ? "unknown" : ip);
        }
        return CommonConstants.CacheKey.RATE_LIMIT + "anno:" + name + ":" + byPart;
    }

    private String getClientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) {
                return null;
            }
            HttpServletRequest req = attrs.getRequest();
            String ip = req.getHeader("X-Forwarded-For");
            if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
                ip = req.getHeader("X-Real-IP");
            }
            if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
                ip = req.getRemoteAddr();
            }
            if (ip != null && ip.contains(",")) {
                ip = ip.split(",")[0].trim();
            }
            return ip;
        } catch (Exception e) {
            return null;
        }
    }

    private Long currentUserIdSafe() {
        try {
            return SecurityUtil.getCurrentUserId();
        } catch (Exception e) {
            return null;
        }
    }
}
