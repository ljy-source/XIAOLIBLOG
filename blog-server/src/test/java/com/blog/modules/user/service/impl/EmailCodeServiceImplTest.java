package com.blog.modules.user.service.impl;

import com.blog.common.constant.CommonConstants;
import com.blog.common.exception.BizException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.Duration;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * EmailCodeServiceImpl 单元测试：覆盖单 IP 限流、验证码校验、冷却逻辑、
 * 以及 update-email 类型的邮件文案。Redis 与邮件发送均用 Mockito 隔离，
 * 不依赖真实 Redis / SMTP。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmailCodeServiceImplTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private JavaMailSender mailSender;
    @Mock
    private ValueOperations<String, String> valueOps;

    private EmailCodeServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new EmailCodeServiceImpl(redisTemplate, mailSender);
        // 通过反射注入 @Value 字段，模拟配置
        setField(service, "mailFrom", "noreply@example.com");
        setField(service, "siteName", "小李日记");
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
    }

    private void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void sendCode_storesCodeAndSendsEmail() {
        when(valueOps.increment(any())).thenReturn(1L);
        when(redisTemplate.hasKey(any())).thenReturn(false);
        when(valueOps.get(buildKey("new@example.com", "update-email"))).thenReturn("123456");

        service.sendCode("new@example.com", "update-email", "127.0.0.1");

        // 验证码写入 Redis（sendCode 同时写验证码与冷却，故 >=1 次）
        verify(valueOps, atLeastOnce()).set(any(), any(), any(Duration.class));
        // 邮件真正发出，标题应含"修改邮箱"
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertTrue(Objects.requireNonNull(captor.getValue().getSubject()).contains("修改邮箱"));
        // 校验通过
        assertTrue(service.verifyCode("new@example.com", "update-email", "123456"));
    }

    @Test
    void sendCode_registerType_showsRegisterSubject() {
        when(valueOps.increment(any())).thenReturn(1L);
        when(redisTemplate.hasKey(any())).thenReturn(false);

        service.sendCode("u@example.com", "register", "127.0.0.1");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertTrue(Objects.requireNonNull(captor.getValue().getSubject()).contains("注册"));
    }

    @Test
    void sendCode_proceedsWhenIpCountHigh_becauseAspectEnforcesLimit() {
        // IP 限流已统一收敛到 @RateLimit 切面（本单测不走 AOP，故服务自身不再抛 429）。
        // 这里断言：即便 Redis INCR 返回很大的计数，服务方法本身仍按正常流程写入并发送。
        when(valueOps.increment(any())).thenReturn(11L);
        when(redisTemplate.hasKey(any())).thenReturn(false);
        when(valueOps.get(buildKey("u@example.com", "login"))).thenReturn("123456");

        service.sendCode("u@example.com", "login", "127.0.0.1");

        verify(mailSender).send(any(SimpleMailMessage.class));
        verify(valueOps, atLeastOnce()).set(any(), any(), any(Duration.class));
    }

    @Test
    void sendCode_cooldownBlocksResend() {
        when(valueOps.increment(any())).thenReturn(1L);
        // 冷却 key 存在 → 拒绝
        when(redisTemplate.hasKey(any())).thenReturn(true);

        BizException ex = assertThrows(BizException.class,
                () -> service.sendCode("u@example.com", "login", "127.0.0.1"));
        assertEquals(429, ex.getCode());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void verifyCode_wrongCode_returnsFalse() {
        when(valueOps.get(buildKey("u@example.com", "register"))).thenReturn("111111");
        assertFalse(service.verifyCode("u@example.com", "register", "222222"));
    }

    @Test
    void verifyCode_expired_returnsFalse() {
        when(valueOps.get(buildKey("u@example.com", "register"))).thenReturn(null);
        assertFalse(service.verifyCode("u@example.com", "register", "111111"));
    }

    @Test
    void deleteCode_removesKey() {
        service.deleteCode("u@example.com", "register");
        verify(redisTemplate).delete(buildKey("u@example.com", "register"));
    }

    private String buildKey(String email, String type) {
        return CommonConstants.CacheKey.PREFIX + "email:code:" + type + ":" + email;
    }
}
