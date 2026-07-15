package com.blog.modules.comment.controller;

import com.blog.common.ratelimit.RateLimit;
import com.blog.common.result.PageResult;
import com.blog.common.result.Result;
import com.blog.modules.comment.dto.CommentSaveDTO;
import com.blog.modules.comment.entity.Comment;
import com.blog.modules.comment.service.CommentReportService;
import com.blog.modules.comment.service.CommentService;
import com.blog.modules.comment.vo.CommentReportVO;
import com.blog.modules.comment.vo.CommentVO;
import com.blog.modules.log.service.impl.LogServiceImpl;
import com.blog.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "评论")
@RestController
@RequestMapping("/api/v1/comments")
@RequiredArgsConstructor
@Validated
public class CommentController {

    private final CommentService commentService;
    private final CommentReportService reportService;

    @Operation(summary = "举报评论")
    @PostMapping("/{id}/report")
    @PreAuthorize("isAuthenticated()")
    public Result<Void> report(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, String> body) {
        String reason = body != null ? body.get("reason") : null;
        reportService.report(id, SecurityUtil.getCurrentUserId(), reason);
        return Result.success();
    }

    @Operation(summary = "管理端-举报分页")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/reports")
    public Result<PageResult<CommentReportVO>> pageReports(
            @RequestParam(defaultValue = "1") @Min(1) long pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Integer status) {
        return Result.success(reportService.pageReports(pageNum, pageSize, status));
    }

    @Operation(summary = "管理端-处理举报")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/reports/{id}")
    public Result<Void> handleReport(@PathVariable Long id, @RequestParam Integer status) {
        reportService.handle(id, status);
        return Result.success();
    }

    @Operation(summary = "某文章评论列表（全量，兼容旧调用）")
    @GetMapping
    public Result<List<CommentVO>> list(@RequestParam Long articleId) {
        return Result.success(commentService.listByArticle(articleId));
    }

    @Operation(summary = "某文章评论分页（顶层分页，子回复跟随）")
    @GetMapping("/page")
    public Result<PageResult<CommentVO>> page(
            @RequestParam Long articleId,
            @RequestParam(defaultValue = "1") @Min(1) long pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) long pageSize) {
        return Result.success(commentService.pageByArticle(articleId, pageNum, pageSize));
    }

    @Operation(summary = "发表评论")
    @RateLimit(name = "comment-create", by = "ip", limit = 10, window = 60, message = "评论过于频繁，请稍后再试")
    @PostMapping
    public Result<CommentVO> create(@Valid @RequestBody CommentSaveDTO dto) {
        Long uid = SecurityUtil.getCurrentUserIdNullable();
        return Result.success(commentService.create(dto, uid, LogServiceImpl.currentIp()));
    }

    @Operation(summary = "点赞/取消点赞评论")
    @RateLimit(name = "comment-like", by = "ip-user", limit = 30, window = 60, message = "操作过于频繁，请稍后再试")
    @PostMapping("/{id}/like")
    public Result<Map<String, Object>> like(@PathVariable Long id) {
        boolean on = commentService.toggleLike(id, SecurityUtil.getCurrentUserId());
        return Result.success(Map.of("liked", on));
    }

    @Operation(summary = "删除评论 (登录用户/管理员)")
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Long uid = SecurityUtil.getCurrentUserId();
        boolean admin = SecurityUtil.isAdmin();
        commentService.delete(id, uid, admin);
        return Result.success();
    }

    @Operation(summary = "管理端-分页")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/page")
    public Result<PageResult<Comment>> pageAdmin(
            @RequestParam(defaultValue = "1") @Min(1) long pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Long articleId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return Result.success(commentService.pageAdmin(pageNum, pageSize, articleId, status, keyword));
    }

    @Operation(summary = "管理端-修改状态")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        commentService.updateStatus(id, status);
        return Result.success();
    }
}
