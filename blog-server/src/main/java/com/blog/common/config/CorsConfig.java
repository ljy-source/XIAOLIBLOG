package com.blog.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.ArrayList;
import java.util.List;

/**
 * CORS 跨域配置
 */
@Configuration
@ConfigurationProperties(prefix = "blog.cors")
public class CorsConfig {

    /** 允许的前端来源，对应 application.yml 中的 blog.cors.allowed-origins */
    private List<String> allowedOrigins = new ArrayList<>();

    private final Environment environment;

    public CorsConfig(Environment environment) {
        this.environment = environment;
    }

    public void setAllowedOrigins(List<String> allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    public List<String> getAllowedOrigins() {
        return allowedOrigins;
    }

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();

        // 生产/部署环境优先从环境变量 BLOG_CORS_ORIGINS（逗号分隔）读取真实域名，
        // 避免把 localhost 写死进 YAML。变量为空时回退到 YAML 配置的来源列表。
        List<String> envOrigins = readEnvOrigins();
        List<String> origins = (envOrigins != null && !envOrigins.isEmpty()) ? envOrigins : allowedOrigins;

        if (origins == null || origins.isEmpty()) {
            // 未显式配置来源时：
            // - dev 环境回退到本地开发默认值（web 5174 / admin 5175 等跨端口调试）
            // - 非 dev 环境不添加任何来源，跨域默认拒绝（避免生产误配导致凭证被任意源携带）
            if (environment.acceptsProfiles(Profiles.of("dev"))) {
                config.addAllowedOriginPattern("http://localhost:*");
                config.addAllowedOriginPattern("http://127.0.0.1:*");
            }
        } else {
            for (String origin : origins) {
                if (origin == null || origin.isBlank()) continue;
                origin = origin.trim();
                if (origin.contains("*")) {
                    config.addAllowedOriginPattern(origin);
                } else {
                    config.addAllowedOrigin(origin);
                }
            }
        }
        // 收紧 header/method 白名单：allowCredentials=true 时不宜全放开
        config.addAllowedHeader("Authorization");
        config.addAllowedHeader("Content-Type");
        config.addAllowedHeader("X-Requested-With");
        config.addAllowedHeader("Accept");
        config.addAllowedMethod("GET");
        config.addAllowedMethod("POST");
        config.addAllowedMethod("PUT");
        config.addAllowedMethod("DELETE");
        config.addAllowedMethod("OPTIONS");
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);
        config.addExposedHeader("Authorization");

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }

    /** 从环境变量 BLOG_CORS_ORIGINS 读取逗号分隔的来源列表（去掉空项） */
    private List<String> readEnvOrigins() {
        String raw = environment.getProperty("BLOG_CORS_ORIGINS");
        if (raw == null || raw.isBlank()) {
            return null;
        }
        List<String> list = new ArrayList<>();
        for (String part : raw.split(",")) {
            if (part != null && !part.trim().isBlank()) {
                list.add(part.trim());
            }
        }
        return list.isEmpty() ? null : list;
    }
}
