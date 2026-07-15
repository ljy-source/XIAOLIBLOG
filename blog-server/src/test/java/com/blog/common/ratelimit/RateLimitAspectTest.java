package com.blog.common.ratelimit;

import com.blog.common.constant.CommonConstants;
import com.blog.common.exception.BizException;
import com.blog.modules.agent.controller.AgentChatController;
import com.blog.security.LoginUser;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * RateLimitAspect 单元测试：覆盖固定窗口计数（tryAcquire）、key 构造（buildKey）、
 * 按用户/角色配额解析（resolveQuota），以及 @Around 在超限时抛出 429 或免限流放行。
 * Redis 用 Mockito 隔离，不依赖真实 Redis；登录态用真实 SecurityContextHolder 驱动。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RateLimitAspectTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOps;
    @Mock
    private RateLimitProperties props;

    private RateLimitAspect aspect;

    @BeforeEach
    void setUp() {
        aspect = new RateLimitAspect(redisTemplate, props);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(props.isEnabled()).thenReturn(true);
        when(props.getDefaultQps()).thenReturn(100);
        when(props.getDefaultWindow()).thenReturn(60);
    }

    @AfterEach
    void tearDown() {
        // 每个用例独立，避免登录态泄漏到其它用例
        SecurityContextHolder.clearContext();
    }

    /** 在 SecurityContextHolder 中放入指定角色的登录用户（status=1 视为启用）。 */
    private void authenticateAs(int role) {
        LoginUser lu = new LoginUser(1L, "tester", "pwd", role, 1);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(lu, null, lu.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void tryAcquire_allowsWithinLimit() {
        when(valueOps.increment("k")).thenReturn(1L);
        assertTrue(aspect.tryAcquire("k", 10, 60));
    }

    @Test
    void tryAcquire_blocksWhenOverLimit() {
        when(valueOps.increment("k")).thenReturn(11L);
        assertFalse(aspect.tryAcquire("k", 10, 60));
    }

    @Test
    void tryAcquire_setsExpireOnFirstHit() {
        when(valueOps.increment("k")).thenReturn(1L);
        aspect.tryAcquire("k", 10, 60);
        verify(redisTemplate).expire(eq("k"), eq(Duration.ofSeconds(60)));
    }

    @Test
    void tryAcquire_redisNullDoesNotThrow() {
        when(valueOps.increment("k")).thenReturn(null);
        assertTrue(aspect.tryAcquire("k", 10, 60));
    }

    @Test
    void around_throwsWhenOverLimit() throws Throwable {
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        when(pjp.proceed()).thenReturn("ok");
        RateLimit rl = mock(RateLimit.class);
        when(rl.name()).thenReturn("t");
        when(rl.by()).thenReturn("ip");
        when(rl.limit()).thenReturn(10);
        when(rl.window()).thenReturn(60);
        when(rl.message()).thenReturn("too many");
        when(valueOps.increment(any())).thenReturn(11L);

        BizException ex = org.junit.jupiter.api.Assertions.assertThrows(BizException.class,
                () -> aspect.around(pjp, rl));
        assertEquals(429, ex.getCode());
        verify(pjp, never()).proceed();
    }

    @Test
    void buildKey_usesClassNameMethodAndByMode() {
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        Signature sig = mock(Signature.class);
        when(sig.getDeclaringType()).thenReturn(AgentChatController.class);
        when(sig.getName()).thenReturn("chat");
        when(pjp.getSignature()).thenReturn(sig);

        RateLimit rl = mock(RateLimit.class);
        when(rl.name()).thenReturn("");
        when(rl.by()).thenReturn("ip-user");

        String key = aspect.buildKey(pjp, rl);
        assertTrue(key.contains("blog:rate:anno:"));
        assertTrue(key.contains("AgentChatController#chat"));
        assertTrue(key.contains("ip-user") || key.contains("ip?"));
    }

    // ===== 按用户配额细化（resolveQuota） =====

    @Test
    void resolveQuota_adminUnlimited_returnsUnlimited() {
        authenticateAs(CommonConstants.Role.ADMIN);
        when(props.isAdminUnlimited()).thenReturn(true);

        RateLimit rl = mock(RateLimit.class);
        when(rl.by()).thenReturn("user");
        when(rl.limit()).thenReturn(30);
        when(rl.window()).thenReturn(60);

        RateQuota q = aspect.resolveQuota(rl);
        assertTrue(q.unlimited());
    }

    @Test
    void resolveQuota_roleOverride_appliesLimitAndWindow() {
        authenticateAs(CommonConstants.Role.USER);
        when(props.isAdminUnlimited()).thenReturn(true);
        Map<Integer, RateLimitProperties.QuotaConfig> map = new HashMap<>();
        RateLimitProperties.QuotaConfig qc = new RateLimitProperties.QuotaConfig();
        qc.setLimit(60);
        qc.setWindow(30);
        map.put(CommonConstants.Role.USER, qc);
        when(props.getRoleQuota()).thenReturn(map);

        RateLimit rl = mock(RateLimit.class);
        when(rl.by()).thenReturn("user");
        when(rl.limit()).thenReturn(30);
        when(rl.window()).thenReturn(60);

        RateQuota q = aspect.resolveQuota(rl);
        assertFalse(q.unlimited());
        assertEquals(60, q.limit());
        assertEquals(30, q.window());
    }

    @Test
    void resolveQuota_roleOverride_zeroFallsBackToAnnotation() {
        authenticateAs(CommonConstants.Role.USER);
        when(props.isAdminUnlimited()).thenReturn(true);
        Map<Integer, RateLimitProperties.QuotaConfig> map = new HashMap<>();
        RateLimitProperties.QuotaConfig qc = new RateLimitProperties.QuotaConfig(); // limit=0, window=0
        map.put(CommonConstants.Role.USER, qc);
        when(props.getRoleQuota()).thenReturn(map);

        RateLimit rl = mock(RateLimit.class);
        when(rl.by()).thenReturn("user");
        when(rl.limit()).thenReturn(30);
        when(rl.window()).thenReturn(60);

        RateQuota q = aspect.resolveQuota(rl);
        assertFalse(q.unlimited());
        assertEquals(30, q.limit());
        assertEquals(60, q.window());
    }

    @Test
    void resolveQuota_anonymousUsesAnonymousLimit() {
        // 未登录
        when(props.getAnonymousLimit()).thenReturn(5);

        RateLimit rl = mock(RateLimit.class);
        when(rl.by()).thenReturn("ip-user");
        when(rl.limit()).thenReturn(10);
        when(rl.window()).thenReturn(60);

        RateQuota q = aspect.resolveQuota(rl);
        assertFalse(q.unlimited());
        assertEquals(5, q.limit());
        assertEquals(60, q.window());
    }

    @Test
    void resolveQuota_ipOnly_ignoresUserQuota() {
        authenticateAs(CommonConstants.Role.ADMIN);
        when(props.isAdminUnlimited()).thenReturn(true);

        RateLimit rl = mock(RateLimit.class);
        when(rl.by()).thenReturn("ip");
        when(rl.limit()).thenReturn(10);
        when(rl.window()).thenReturn(60);

        RateQuota q = aspect.resolveQuota(rl);
        assertFalse(q.unlimited());
        assertEquals(10, q.limit());
    }

    @Test
    void resolveQuota_defaultWhenNoOverride() {
        authenticateAs(CommonConstants.Role.USER);
        when(props.isAdminUnlimited()).thenReturn(false);
        when(props.getRoleQuota()).thenReturn(null);
        when(props.getAnonymousLimit()).thenReturn(0);

        RateLimit rl = mock(RateLimit.class);
        when(rl.by()).thenReturn("user");
        when(rl.limit()).thenReturn(0);
        when(rl.window()).thenReturn(0);

        RateQuota q = aspect.resolveQuota(rl);
        assertFalse(q.unlimited());
        assertEquals(100, q.limit()); // default-qps
        assertEquals(60, q.window());
    }

    @Test
    void around_adminUnlimited_proceedsWithoutRedis() throws Throwable {
        authenticateAs(CommonConstants.Role.ADMIN);
        when(props.isAdminUnlimited()).thenReturn(true);

        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        when(pjp.proceed()).thenReturn("ok");
        RateLimit rl = mock(RateLimit.class);
        when(rl.by()).thenReturn("user");
        when(rl.limit()).thenReturn(30);
        when(rl.window()).thenReturn(60);

        Object r = aspect.around(pjp, rl);
        assertEquals("ok", r);
        verify(pjp).proceed();
        verify(redisTemplate, never()).opsForValue(); // 免限流，不应触碰 Redis
    }
}
