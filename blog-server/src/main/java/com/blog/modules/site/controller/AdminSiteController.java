package com.blog.modules.site.controller;

import com.blog.common.result.Result;
import com.blog.modules.site.entity.FriendLink;
import com.blog.modules.site.service.SiteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "管理端-站点")
@RestController
@RequestMapping("/api/v1/admin/site")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminSiteController {

    private final SiteService siteService;

    @Operation(summary = "新增友链")
    @PostMapping("/friend-links")
    public Result<Long> add(@RequestBody FriendLink link) {
        return Result.success(siteService.saveFriendLink(link));
    }

    @Operation(summary = "更新友链")
    @PutMapping("/friend-links/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody FriendLink link) {
        siteService.updateFriendLink(id, link);
        return Result.success();
    }

    @Operation(summary = "删除友链")
    @DeleteMapping("/friend-links/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        siteService.deleteFriendLink(id);
        return Result.success();
    }

    @Operation(summary = "保存配置项")
    @PutMapping("/config")
    public Result<Void> saveConfig(@RequestBody Map<String, String> body) {
        siteService.saveConfig(body.get("key"), body.get("value"), body.get("description"));
        return Result.success();
    }

    @Operation(summary = "删除配置项")
    @DeleteMapping("/config/{key}")
    public Result<Void> delConfig(@PathVariable String key) {
        siteService.deleteConfig(key);
        return Result.success();
    }

    @Operation(summary = "批量保存配置项（站点设置页用）")
    @PutMapping("/config/batch")
    public Result<Void> saveBatchConfig(@RequestBody Map<String, String> body) {
        siteService.saveBatchConfig(body);
        return Result.success();
    }
}
