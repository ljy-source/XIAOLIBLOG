package com.blog.modules.user.controller;

import com.blog.common.result.Result;
import com.blog.modules.user.dto.UpdateProfileDTO;
import com.blog.modules.user.service.UserService;
import com.blog.modules.user.vo.UserVO;
import com.blog.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "用户中心")
@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "获取个人信息")
    @GetMapping("/profile")
    public Result<UserVO> profile() {
        return Result.success(userService.getProfile(SecurityUtil.getCurrentUserId()));
    }

    @Operation(summary = "更新个人资料")
    @PutMapping("/profile")
    public Result<UserVO> updateProfile(@Valid @RequestBody UpdateProfileDTO dto) {
        return Result.success(userService.updateProfile(SecurityUtil.getCurrentUserId(), dto));
    }

    @Data
    public static class PwdDTO {
        @NotBlank
        @Size(min = 6, max = 30)
        private String oldPassword;
        @NotBlank
        @Size(min = 6, max = 30)
        private String newPassword;
    }

    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public Result<UserVO> updatePassword(@Valid @RequestBody PwdDTO dto) {
        return Result.success(userService.updatePassword(SecurityUtil.getCurrentUserId(), dto.getOldPassword(), dto.getNewPassword()));
    }
}
