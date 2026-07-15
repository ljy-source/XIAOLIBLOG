package com.blog.modules.user.controller;

import com.blog.common.result.PageResult;
import com.blog.common.result.Result;
import com.blog.modules.user.service.UserService;
import com.blog.modules.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "管理端-用户")
@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @Operation(summary = "分页")
    @GetMapping
    public Result<PageResult<UserVO>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer role,
            @RequestParam(required = false) Integer status) {
        return Result.success(userService.page(pageNum, pageSize, keyword, role, status));
    }

    @Operation(summary = "所有启用的用户 (下拉等)")
    @GetMapping("/all")
    public Result<List<UserVO>> all() {
        return Result.success(userService.listAll());
    }

    @Operation(summary = "更新状态 (启用/禁用)")
    @PutMapping("/{id}/status")
    public Result<Void> status(@PathVariable Long id, @RequestParam Integer status) {
        userService.adminUpdateStatus(id, status);
        return Result.success();
    }

    @Data
    public static class ResetPwdDTO {
        private String newPassword;
    }

    @Operation(summary = "重置密码")
    @PutMapping("/{id}/password")
    public Result<Void> resetPwd(@PathVariable Long id, @RequestBody ResetPwdDTO dto) {
        userService.adminResetPassword(id, dto.getNewPassword());
        return Result.success();
    }
}
