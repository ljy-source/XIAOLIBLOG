package com.blog.security;

import com.blog.modules.agent.config.AgentProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.CorsFilter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Spring Security 配置
 */
@Configuration
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final RestAuthEntryPoint authEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;
    private final CorsFilter corsFilter;
    private final AgentProperties agentProperties;
    private final Environment environment;

    /** 公开白名单（不含 Swagger/Knife4j：仅 dev profile 额外放开，避免生产误开文档） */
    private static final String[] BASE_WHITE_LIST = {
            "/api/v1/auth/**",
            "/api/v1/articles/**",
            "/api/v1/categories/**",
            "/api/v1/tags/**",
            "/api/v1/archives/**",
            "/api/v1/search",
            "/api/v1/feed/**",
            "/api/v1/comments",
            "/api/v1/comments/**",
            "/api/v1/users/**",
            "/api/v1/friend-links/**",
            "/api/v1/site/config",
            "/api/v1/stats/**",
            "/api/files/view/**",
            "/uploads/**",
            "/favicon.ico",
            "/error"
    };

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // Swagger/Knife4j 文档路径仅在 dev profile 放行；非 dev 即使误开 springdoc 也不会被匿名访问
        List<String> whiteList = new ArrayList<>(Arrays.asList(BASE_WHITE_LIST));
        if (environment.acceptsProfiles(Profiles.of("dev"))) {
            whiteList.add("/v3/api-docs/**");
            whiteList.add("/swagger-ui/**");
            whiteList.add("/swagger-ui.html");
            whiteList.add("/doc.html");
        }

        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> {})
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> {
                    // 纵深防御：CSP / 防 MIME 嗅探 / 防点击劫持 / Referrer / HSTS
                    // 统一用 addHeaderWriter（HeaderWriter 接口在 Spring Security 5.x/6.x 均稳定），
                    // 避免依赖特定版本 HeadersConfigurer 的流式 DSL，提升跨版本兼容性
                    h.addHeaderWriter((request, response) -> response.setHeader("Content-Security-Policy",
                            "default-src 'self'; img-src 'self' data: https:; style-src 'self' 'unsafe-inline'; script-src 'self'; frame-ancestors 'none'"));
                    h.addHeaderWriter((request, response) -> response.setHeader("X-Content-Type-Options", "nosniff"));
                    h.addHeaderWriter((request, response) -> response.setHeader("X-Frame-Options", "DENY"));
                    h.addHeaderWriter((request, response) -> response.setHeader("Referrer-Policy", "no-referrer"));
                    h.addHeaderWriter((request, response) -> response.setHeader("Strict-Transport-Security",
                            "max-age=31536000; includeSubDomains"));
                })
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // 评论举报需登录（虽在 /api/v1/comments/** 白名单内，这里前置拦截）
                        .requestMatchers(HttpMethod.POST, "/api/v1/comments/*/report").authenticated()
                        .requestMatchers(whiteList.toArray(new String[0])).permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/user/**").authenticated()
                        .requestMatchers("/api/v1/agent/chat").access(
                                (authentication, context) -> {
                                    Authentication a = authentication.get();
                                    boolean loggedIn = a != null && a.isAuthenticated()
                                            && !(a instanceof AnonymousAuthenticationToken);
                                    // public-chat=true 时对访客开放；否则仅登录用户
                                    return new AuthorizationDecision(agentProperties.isPublicChat() || loggedIn);
                                })
                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .addFilterBefore(corsFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
