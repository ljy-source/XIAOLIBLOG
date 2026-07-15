package com.blog.security;

import com.blog.common.exception.BizException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 当前登录用户上下文
 */
public final class SecurityUtil {

    private SecurityUtil() {
    }

    public static LoginUser getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw BizException.unauthorized("未登录");
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof LoginUser lu) {
            return lu;
        }
        throw BizException.unauthorized("未登录");
    }

    public static Long getCurrentUserId() {
        return getCurrentUser().getId();
    }

    /**
     * 获取当前登录用户 ID；未登录（匿名/游客）时返回 null，不抛异常。
     * 用于评论等允许匿名访问的场景，避免用 try/catch 吞掉「未登录」异常做正常分支控制。
     */
    public static Long getCurrentUserIdNullable() {
        try {
            return getCurrentUserId();
        } catch (Exception e) {
            return null;
        }
    }

    public static String getCurrentUsername() {
        return getCurrentUser().getUsername();
    }

    public static Integer getCurrentRole() {
        return getCurrentUser().getRole();
    }

    public static boolean isAdmin() {
        try {
            return getCurrentRole() != null && getCurrentRole() == 1;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isAuthenticated() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            return auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof LoginUser;
        } catch (Exception e) {
            return false;
        }
    }
}
