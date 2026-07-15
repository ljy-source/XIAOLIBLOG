package com.blog.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * 鉴权 Cookie 工具：将 access/refresh token 写入 HttpOnly Cookie。
 * - HttpOnly：前端 JS（含被 XSS 注入的脚本）无法读取，杜绝 token 被窃取
 * - SameSite=Lax：缓解跨站 CSRF
 * - Path=/api：仅在后端 API 路径携带
 * - Domain：开发环境用 localhost 使 web/admin 共享；生产改为站点域名
 */
@Component
public class AuthCookieUtil {

    private final String domain;
    private final boolean secure;

    public AuthCookieUtil(
            @Value("${blog.cookie.domain:localhost}") String domain,
            @Value("${blog.cookie.secure:false}") boolean secure) {
        this.domain = domain;
        this.secure = secure;
    }

    public void addTokenCookies(HttpServletRequest request, HttpServletResponse response,
                                String accessToken, String refreshToken,
                                long accessMaxAgeSeconds, long refreshMaxAgeSeconds) {
        boolean useSecure = secure || isSecureRequest(request);
        response.addHeader("Set-Cookie", buildCookie("access_token", accessToken, accessMaxAgeSeconds, useSecure).toString());
        response.addHeader("Set-Cookie", buildCookie("refresh_token", refreshToken, refreshMaxAgeSeconds, useSecure).toString());
    }

    public void clearTokenCookies(HttpServletRequest request, HttpServletResponse response) {
        boolean useSecure = secure || isSecureRequest(request);
        response.addHeader("Set-Cookie", buildCookie("access_token", "", 0, useSecure).toString());
        response.addHeader("Set-Cookie", buildCookie("refresh_token", "", 0, useSecure).toString());
    }

    private ResponseCookie buildCookie(String name, String value, long maxAgeSeconds, boolean useSecure) {
        ResponseCookie.ResponseCookieBuilder b = ResponseCookie.from(name, value)
                .httpOnly(true)
                .sameSite("Lax")
                .path("/api")
                .maxAge(maxAgeSeconds);
        if (domain != null && !domain.isBlank()) {
            b.domain(domain);
        }
        if (useSecure) {
            b.secure(true);
        }
        return b.build();
    }

    /** 判断请求是否经 HTTPS：直接安全连接，或经反向代理以 X-Forwarded-Proto 声明为 https */
    private static boolean isSecureRequest(HttpServletRequest request) {
        if (request == null) return false;
        if (request.isSecure()) return true;
        String proto = request.getHeader("X-Forwarded-Proto");
        return proto != null && proto.equalsIgnoreCase("https");
    }
}
