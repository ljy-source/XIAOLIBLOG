package com.blog.modules.interact.controller;

import com.blog.common.result.Result;
import com.blog.common.constant.CommonConstants;
import com.blog.modules.interact.service.LikeCollectService;
import com.blog.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "点赞收藏")
@RestController
@RequestMapping("/api/v1/interact")
@RequiredArgsConstructor
public class LikeCollectController {

    private final LikeCollectService service;

    @Operation(summary = "切换点赞")
    @PostMapping("/articles/{id}/like")
    @PreAuthorize("isAuthenticated()")
    public Result<Map<String, Object>> like(@PathVariable Long id) {
        boolean on = service.toggle(SecurityUtil.getCurrentUserId(), id, CommonConstants.LikeCollectType.LIKE);
        return Result.success(Map.of("liked", on, "likeCount", service.getArticleCount(id, CommonConstants.LikeCollectType.LIKE)));
    }

    @Operation(summary = "切换收藏")
    @PostMapping("/articles/{id}/collect")
    @PreAuthorize("isAuthenticated()")
    public Result<Map<String, Object>> collect(@PathVariable Long id) {
        boolean on = service.toggle(SecurityUtil.getCurrentUserId(), id, CommonConstants.LikeCollectType.COLLECT);
        return Result.success(Map.of("collected", on, "collectCount", service.getArticleCount(id, CommonConstants.LikeCollectType.COLLECT)));
    }
}
