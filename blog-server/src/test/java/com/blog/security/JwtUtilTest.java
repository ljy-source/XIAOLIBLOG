package com.blog.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JwtUtil 单元测试：覆盖 token 生成/解析、jti 唯一性、access/refresh 类型区分、
 * 篡改与过期 token 的拒绝。纯单元测试，不依赖 Spring 容器。
 */
class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        // 固定一个 >=32 字符的密钥，避免触发随机密钥逻辑
        jwtUtil.setSecret("this-is-a-fixed-test-secret-key-1234567890");
        jwtUtil.setAccessExpireSeconds(7200);
        jwtUtil.setRefreshExpireSeconds(604800);
        jwtUtil.init();
    }

    @Test
    void accessToken_generatedAndParsable() {
        String token = jwtUtil.generateAccessToken(1L, "alice", 1);
        Claims claims = jwtUtil.parse(token);
        assertEquals(1L, ((Number) claims.get("uid")).longValue());
        assertEquals("alice", claims.get("username"));
        assertEquals(1, ((Number) claims.get("role")).intValue());
        assertEquals("access", claims.get("type"));
        assertEquals("1", claims.getSubject());
    }

    @Test
    void refreshToken_hasNoRoleAndTypeRefresh() {
        String token = jwtUtil.generateRefreshToken(2L, "bob");
        Claims claims = jwtUtil.parse(token);
        assertEquals(2L, ((Number) claims.get("uid")).longValue());
        assertEquals("refresh", claims.get("type"));
        // refresh token 不带 role
        assertFalse(claims.containsKey("role"));
    }

    @Test
    void isAccessToken_distinguishesType() {
        String access = jwtUtil.generateAccessToken(1L, "alice", 0);
        String refresh = jwtUtil.generateRefreshToken(1L, "alice");
        assertTrue(jwtUtil.isAccessToken(jwtUtil.parse(access)));
        assertFalse(jwtUtil.isAccessToken(jwtUtil.parse(refresh)));
    }

    @Test
    void jti_isUniquePerToken() {
        String a = jwtUtil.generateAccessToken(1L, "alice", 0);
        String b = jwtUtil.generateAccessToken(1L, "alice", 0);
        String jtiA = jwtUtil.getJti(a);
        String jtiB = jwtUtil.getJti(b);
        assertNotNull(jtiA);
        assertNotNull(jtiB);
        // 每个 token 的 jti 应唯一，供黑名单/刷新集合按 token 标识
        org.junit.jupiter.api.Assertions.assertNotEquals(jtiA, jtiB);
    }

    @Test
    void tamperedToken_isRejected() {
        String token = jwtUtil.generateAccessToken(1L, "alice", 0);
        String tampered = token.substring(0, token.length() - 3) + "abc";
        assertThrows(Exception.class, () -> jwtUtil.parse(tampered));
    }

    @Test
    void tokenWithWrongSecret_isRejected() {
        String token = jwtUtil.generateAccessToken(1L, "alice", 0);
        JwtUtil other = new JwtUtil();
        other.setSecret("another-fixed-test-secret-key-0987654321");
        other.init();
        assertThrows(Exception.class, () -> other.parse(token));
    }

    @Test
    void expiredToken_isRejected() {
        JwtUtil shortLived = new JwtUtil();
        shortLived.setSecret("this-is-a-fixed-test-secret-key-1234567890");
        shortLived.setAccessExpireSeconds(-1); // 立即过期
        shortLived.init();
        String token = shortLived.generateAccessToken(1L, "alice", 0);
        assertThrows(Exception.class, () -> jwtUtil.parse(token));
    }
}
