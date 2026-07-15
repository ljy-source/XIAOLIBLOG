package com.blog.security;

import com.blog.common.constant.CommonConstants;
import com.blog.modules.user.entity.User;
import com.blog.modules.user.mapper.UserMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JWT 认证过滤器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;
    private final UserMapper userMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = resolveToken(request);
        if (StringUtils.hasText(token)) {
            try {
                Claims claims = jwtUtil.parse(token);
                if (!jwtUtil.isAccessToken(claims)) {
                    log.debug("非 access token, 跳过");
                } else {
                    String jti = claims.getId() != null ? claims.getId() : String.valueOf(claims.get("uid", Long.class));
                    String blacklistKey = CommonConstants.CacheKey.JWT_BLACKLIST + jti;
                    if (Boolean.TRUE.equals(redisTemplate.hasKey(blacklistKey))) {
                        log.debug("token 已在黑名单");
                    } else {
                        Long uid = claims.get("uid", Long.class);
                        if (uid != null) {
                            // 每次请求查 DB 获取最新 role / status，避免 token 中固化的旧角色
                            // 在用户被降级 / 封禁后仍持权（selectById 走主键索引，开销很小）
                            User user = userMapper.selectById(uid);
                            if (user == null) {
                                log.debug("uid={} 用户不存在, 跳过认证", uid);
                            } else if (user.getStatus() != null && user.getStatus() == 0) {
                                log.debug("uid={} 账号已禁用, 跳过认证", uid);
                            } else {
                                Integer currentRole = user.getRole();
                                LoginUser loginUser = new LoginUser(uid, user.getUsername(), "", currentRole, 1);
                                UsernamePasswordAuthenticationToken auth =
                                        new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());
                                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                                SecurityContextHolder.getContext().setAuthentication(auth);
                            }
                        }
                    }
                }
            } catch (JwtException ex) {
                log.debug("JWT 解析失败: {}", ex.getMessage());
            } catch (Exception ex) {
                log.warn("JWT 过滤器异常", ex);
            }
        }
        chain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String bearer = request.getHeader(jwtUtil.getHeader());
        if (StringUtils.hasText(bearer) && bearer.startsWith(jwtUtil.getPrefix())) {
            return bearer.substring(jwtUtil.getPrefix().length());
        }
        // 回退：从 HttpOnly Cookie 读取 access_token（推荐方式，防 XSS 窃取）
        String fromCookie = getCookieValue(request, "access_token");
        if (StringUtils.hasText(fromCookie)) {
            return fromCookie;
        }
        return null;
    }

    private String getCookieValue(HttpServletRequest request, String name) {
        if (request.getCookies() == null) return null;
        for (jakarta.servlet.http.Cookie c : request.getCookies()) {
            if (name.equals(c.getName())) return c.getValue();
        }
        return null;
    }
}
