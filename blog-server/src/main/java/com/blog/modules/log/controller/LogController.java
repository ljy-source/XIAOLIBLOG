package com.blog.modules.log.controller;

import com.blog.common.result.PageResult;
import com.blog.common.result.Result;
import com.blog.modules.log.entity.LoginLog;
import com.blog.modules.log.entity.OperationLog;
import com.blog.modules.log.service.LogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "日志管理")
@RestController
@RequestMapping("/api/v1/admin/logs")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class LogController {

    private final LogService logService;

    @Operation(summary = "登录日志")
    @GetMapping("/login")
    public Result<PageResult<LoginLog>> login(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String keyword) {
        return Result.success(logService.pageLoginLog(pageNum, pageSize, keyword));
    }

    @Operation(summary = "操作日志")
    @GetMapping("/operation")
    public Result<PageResult<OperationLog>> op(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long userId) {
        return Result.success(logService.pageOperationLog(pageNum, pageSize, keyword, userId));
    }
}
