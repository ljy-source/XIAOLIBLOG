package com.blog.modules.site.controller;

import com.blog.common.result.Result;
import com.blog.modules.site.entity.FriendLink;
import com.blog.modules.site.service.SiteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "站点")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SiteController {

    private final SiteService siteService;

    @Operation(summary = "友链列表 (公开)")
    @GetMapping("/friend-links")
    public Result<List<FriendLink>> friendLinks() {
        return Result.success(siteService.listFriendLinks());
    }

    @Operation(summary = "站点配置 (公开)")
    @GetMapping("/site/config")
    public Result<Map<String, String>> siteConfig() {
        return Result.success(siteService.getConfigMap());
    }
}
