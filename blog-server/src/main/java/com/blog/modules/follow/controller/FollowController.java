package com.blog.modules.follow.controller;

import com.blog.common.result.PageResult;
import com.blog.common.result.Result;
import com.blog.modules.follow.service.FollowService;
import com.blog.modules.user.vo.UserVO;
import com.blog.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "关注")
@RestController
@RequestMapping("/api/v1/follow")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @Operation(summary = "关注/取消关注")
    @PostMapping("/{authorId}/toggle")
    @PreAuthorize("isAuthenticated()")
    public Result<Map<String, Object>> toggle(@PathVariable Long authorId) {
        boolean following = followService.toggle(SecurityUtil.getCurrentUserId(), authorId);
        return Result.success(Map.of("following", following));
    }

    @Operation(summary = "是否已关注")
    @GetMapping("/{authorId}/status")
    public Result<Map<String, Object>> status(@PathVariable Long authorId) {
        boolean following = followService.isFollowing(SecurityUtil.getCurrentUserIdNullable(), authorId);
        return Result.success(Map.of("following", following));
    }

    @Operation(summary = "粉丝列表")
    @GetMapping("/{authorId}/followers")
    public Result<PageResult<UserVO>> followers(
            @PathVariable Long authorId,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "20") long pageSize) {
        return Result.success(followService.listFollowers(authorId, pageNum, pageSize));
    }

    @Operation(summary = "我关注的人")
    @GetMapping("/me/following")
    @PreAuthorize("isAuthenticated()")
    public Result<PageResult<UserVO>> following(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "20") long pageSize) {
        return Result.success(followService.listFollowing(SecurityUtil.getCurrentUserId(), pageNum, pageSize));
    }

    @Operation(summary = "作者关注统计")
    @GetMapping("/stats/{authorId}")
    public Result<Map<String, Object>> stats(@PathVariable Long authorId) {
        return Result.success(Map.of(
                "followers", followService.followerCount(authorId),
                "following", followService.followingCount(authorId)));
    }
}
