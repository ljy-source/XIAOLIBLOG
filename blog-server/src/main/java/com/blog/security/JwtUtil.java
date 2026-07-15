package com.blog.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * JWT 工具
 */
@Slf4j
@Data
@Component
@ConfigurationProperties(prefix = "blog.jwt")
public class JwtUtil {

    private String secret;
    private long accessExpireSeconds = 7200;
    private long refreshExpireSeconds = 604800;
    private String header = "Authorization";
    private String prefix = "Bearer ";

    private SecretKey key;

    public void init() {
        if (secret == null || secret.isBlank()) {
            // 未配置密钥：生成一次性随机密钥（仅当前 JVM 生命周期有效，重启后失效）。
            // 生产环境必须通过环境变量 BLOG_JWT_SECRET 配置 >= 32 字符的密钥。
            secret = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(SecureRandom.getSeed(32));
            log.warn("blog.jwt.secret 未配置，已生成临时随机密钥（重启后失效）。"
                    + "生产环境请通过环境变量 BLOG_JWT_SECRET 配置 >= 32 字符的密钥。");
        } else if (secret.length() < 32) {
            throw new IllegalStateException("blog.jwt.secret 必须 >= 32 字符");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        log.info("JWT util initialized, accessExpire={}s, refreshExpire={}s", accessExpireSeconds, refreshExpireSeconds);
    }

    private SecretKey getKey() {
        if (key == null) {
            init();
        }
        return key;
    }

    public String generateAccessToken(Long userId, String username, Integer role) {
        return buildToken(userId, username, role, "access", accessExpireSeconds);
    }

    public String generateRefreshToken(Long userId, String username) {
        return buildToken(userId, username, null, "refresh", refreshExpireSeconds);
    }

    private String buildToken(Long userId, String username, Integer role, String type, long ttl) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("uid", userId);
        claims.put("username", username);
        if (role != null) {
            claims.put("role", role);
        }
        claims.put("type", type);
        Date now = new Date();
        Date exp = new Date(now.getTime() + ttl * 1000);
        return Jwts.builder()
                .id(UUID.randomUUID().toString())   // jti, 供黑名单按 token 唯一标识拉黑
                .claims(claims)
                .subject(String.valueOf(userId))
                .issuedAt(now)
                .expiration(exp)
                .signWith(getKey())
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isAccessToken(Claims claims) {
        return "access".equals(claims.get("type"));
    }

    /** 取 token 的 jti（唯一标识），用于刷新 token 存储与黑名单 */
    public String getJti(String token) {
        return parse(token).getId();
    }

    public long getAccessExpireSeconds() {
        return accessExpireSeconds;
    }
}
