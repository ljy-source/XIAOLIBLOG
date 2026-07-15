package com.blog.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 启动期安全护栏：仅在「非 dev」环境下生效。
 * 目的——避免开发环境的弱默认值（固定 JWT 密钥、agent 向访客开放等）被误带到生产。
 * 本地开发（dev profile）保留便利默认值，不做任何拦截。
 */
@Slf4j
@Component
public class SecurityStartupGuard implements ApplicationRunner {

    /** 与 application-dev.yml 中的开发默认密钥保持一致，用于识别“沿用了 dev 默认密钥”的情况 */
    private static final String DEV_JWT_SECRET_DEFAULT =
            "blog-system-dev-jwt-secret-key-please-change-in-prod-2024";

    private final Environment env;

    public SecurityStartupGuard(Environment env) {
        this.env = env;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> profiles = Arrays.asList(env.getActiveProfiles());
        if (profiles.contains("dev")) {
            // 本地开发：保留便利默认值，不做硬性拦截
            return;
        }

        // 1) JWT 密钥：生产必须显式设置，禁止空值或沿用开发默认密钥
        String jwtSecret = env.getProperty("blog.jwt.secret", "");
        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalStateException(
                    "生产环境必须设置环境变量 BLOG_JWT_SECRET（>=32 字符），当前为空，拒绝启动。");
        }
        if (DEV_JWT_SECRET_DEFAULT.equals(jwtSecret)) {
            throw new IllegalStateException(
                    "检测到使用了开发环境默认 JWT 密钥，生产环境必须更换为独立密钥，拒绝启动。");
        }

        // 2) Agent 配置告警：生产不应向匿名访客开放对话，且 mock 仅用于本地演示
        boolean agentEnabled = env.getProperty("blog.agent.enabled", Boolean.class, false);
        boolean agentMock = env.getProperty("blog.agent.mock", Boolean.class, false);
        boolean publicChat = env.getProperty("blog.agent.public-chat", Boolean.class, false);
        if (agentEnabled && agentMock) {
            log.warn("安全提醒：生产环境开启了 blog.agent.mock=true，将用规则结果替代真实模型，请确认是否符合预期。");
        }
        if (publicChat) {
            log.warn("安全提醒：生产环境开启了 blog.agent.public-chat=true，未登录访客可直接调用对话接口，"
                    + "存在被滥用的风险，建议关闭。");
        }

        // 3) CORS 白名单：非 dev 环境必须由 BLOG_CORS_ORIGINS 显式注入真实域名，
        //    禁止留空（否则跨域默认拒绝，前端所有请求失败）。
        String corsOrigins = env.getProperty("BLOG_CORS_ORIGINS", "");
        if (corsOrigins == null || corsOrigins.isBlank()) {
            throw new IllegalStateException(
                    "生产环境必须设置环境变量 BLOG_CORS_ORIGINS（逗号分隔的真实前端域名，如 "
                    + "https://blog.example.com,https://admin.example.com），当前为空，拒绝启动。");
        }

        // 4) Redis 密码：非 dev 环境禁止空密码，避免云上被未授权访问。
        String redisPassword = env.getProperty("spring.data.redis.password", "");
        if (redisPassword == null || redisPassword.isBlank()) {
            throw new IllegalStateException(
                    "生产环境必须设置环境变量 REDIS_PASSWORD（Redis 密码），当前为空，拒绝启动。");
        }

        // 5) Cookie 域名：生产必须显式设置，且与前端域名一致。
        String cookieDomain = env.getProperty("blog.cookie.domain", "");
        if (cookieDomain == null || cookieDomain.isBlank() || "localhost".equals(cookieDomain)) {
            throw new IllegalStateException(
                    "生产环境必须设置环境变量 BLOG_COOKIE_DOMAIN 为真实站点域名（非 localhost），当前为「"
                    + cookieDomain + "」，拒绝启动。");
        }
    }
}
