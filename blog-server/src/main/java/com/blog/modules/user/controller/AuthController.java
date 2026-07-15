package com.blog.modules.user.controller;

import com.blog.common.result.Result;
import com.blog.common.ratelimit.RateLimit;
import com.blog.modules.log.service.impl.LogServiceImpl;
import com.blog.modules.user.dto.EmailCodeDTO;
import com.blog.modules.user.dto.EmailLoginDTO;
import com.blog.modules.user.dto.LoginDTO;
import com.blog.modules.user.dto.RegisterDTO;
import com.blog.modules.user.dto.UpdateProfileDTO;
import com.blog.modules.user.service.EmailCodeService;
import com.blog.modules.user.service.UserService;
import com.blog.modules.user.vo.LoginVO;
import com.blog.modules.user.vo.UserVO;
import com.blog.security.AuthCookieUtil;
import com.blog.security.JwtUtil;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Tag(name = "用户认证")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final AuthCookieUtil authCookieUtil;
    private final EmailCodeService emailCodeService;

    @Operation(summary = "用户登录（用户名密码）")
    @PostMapping("/login")
    @RateLimit(name = "login", by = "ip", limit = 10, window = 60,
            message = "登录尝试过于频繁，请稍后再试")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto, HttpServletRequest request, HttpServletResponse response) {
        LoginVO vo = userService.login(dto, LogServiceImpl.currentIp());
        authCookieUtil.addTokenCookies(request, response, vo.getAccessToken(), vo.getRefreshToken(),
                jwtUtil.getAccessExpireSeconds(), jwtUtil.getRefreshExpireSeconds());
        return Result.success(vo);
    }

    @Operation(summary = "用户登录（邮箱验证码）")
    @PostMapping("/login-by-email")
    @RateLimit(name = "login-email", by = "ip", limit = 5, window = 60,
            message = "登录尝试过于频繁，请稍后再试")
    public Result<LoginVO> loginByEmail(@Valid @RequestBody EmailLoginDTO dto, HttpServletRequest request, HttpServletResponse response) {
        LoginVO vo = userService.loginByEmailCode(dto, LogServiceImpl.currentIp());
        authCookieUtil.addTokenCookies(request, response, vo.getAccessToken(), vo.getRefreshToken(),
                jwtUtil.getAccessExpireSeconds(), jwtUtil.getRefreshExpireSeconds());
        return Result.success(vo);
    }

    @Operation(summary = "发送邮箱验证码")
    @PostMapping("/send-email-code")
    public Result<Void> sendEmailCode(@Valid @RequestBody EmailCodeDTO dto) {
        emailCodeService.sendCode(dto.getEmail(), dto.getType(), LogServiceImpl.currentIp());
        return Result.success();
    }

    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.success(userService.register(dto));
    }

    @Operation(summary = "刷新 Token")
    @PostMapping("/refresh")
    public Result<LoginVO> refresh(@RequestParam(value = "refreshToken", required = false) String refreshToken,
                                   HttpServletRequest request, HttpServletResponse response) {
        String rt = (refreshToken != null && !refreshToken.isBlank()) ? refreshToken : readCookie(request, "refresh_token");
        LoginVO vo = userService.refreshToken(rt);
        authCookieUtil.addTokenCookies(request, response, vo.getAccessToken(), vo.getRefreshToken(),
                jwtUtil.getAccessExpireSeconds(), jwtUtil.getRefreshExpireSeconds());
        return Result.success(vo);
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        // 解析当前请求 access token 的 jti, 把它(而不是 userId)拉入黑名单
        String bearer = request.getHeader(jwtUtil.getHeader());
        String jti = null;
        Long uid = null;
        if (StringUtils.hasText(bearer) && bearer.startsWith(jwtUtil.getPrefix())) {
            String token = bearer.substring(jwtUtil.getPrefix().length());
            try {
                Claims claims = jwtUtil.parse(token);
                jti = claims.getId();
                uid = claims.get("uid", Long.class);
            } catch (Exception ex) {
                log.debug("logout 解析 token 失败, 忽略: {}", ex.getMessage());
            }
        }
        userService.logout(jti, uid);
        // 清除 HttpOnly Cookie，避免 token 残留在浏览器
        authCookieUtil.clearTokenCookies(request, response);
        return Result.success();
    }

    private String readCookie(HttpServletRequest request, String name) {
        if (request.getCookies() == null) return null;
        for (Cookie c : request.getCookies()) {
            if (name.equals(c.getName())) return c.getValue();
        }
        return null;
    }
}
