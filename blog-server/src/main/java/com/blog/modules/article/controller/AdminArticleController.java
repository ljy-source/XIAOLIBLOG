package com.blog.modules.article.controller;

import com.blog.common.constant.CommonConstants;
import com.blog.common.result.PageResult;
import com.blog.common.result.Result;
import com.blog.modules.article.dto.ArticleQueryDTO;
import com.blog.modules.article.dto.ArticleSaveDTO;
import com.blog.modules.article.service.ArticleService;
import com.blog.modules.article.vo.ArticleVO;
import com.blog.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "文章后台")
@RestController
@RequestMapping("/api/v1/admin/articles")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminArticleController {

    private final ArticleService articleService;

    @Operation(summary = "管理端-文章分页")
    @GetMapping
    public Result<PageResult<ArticleVO>> page(ArticleQueryDTO q) {
        return Result.success(articleService.page(q));
    }

    @Operation(summary = "新增文章")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody ArticleSaveDTO dto) {
        return Result.success(articleService.create(dto, SecurityUtil.getCurrentUserId()));
    }

    @Operation(summary = "更新文章")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ArticleSaveDTO dto) {
        articleService.update(id, dto, SecurityUtil.getCurrentUserId());
        return Result.success();
    }

    @Operation(summary = "删除文章")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        articleService.delete(id, SecurityUtil.getCurrentUserId());
        return Result.success();
    }

    @Operation(summary = "更新状态 (草稿/发布/下架)")
    @PutMapping("/{id}/status")
    public Result<Void> status(@PathVariable Long id, @RequestParam Integer status) {
        articleService.updateStatus(id, status, SecurityUtil.getCurrentUserId());
        return Result.success();
    }

    @Operation(summary = "置顶/精华")
    @PutMapping("/{id}/flags")
    public Result<Void> flags(@PathVariable Long id,
                              @RequestParam(required = false) Integer isTop,
                              @RequestParam(required = false) Integer isFeatured) {
        articleService.updateTopFeatured(id, isTop, isFeatured, SecurityUtil.getCurrentUserId());
        return Result.success();
    }

    @Operation(summary = "审核通过（待审核 → 已发布）")
    @PutMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id) {
        articleService.updateStatus(id, CommonConstants.ArticleStatus.PUBLISHED, SecurityUtil.getCurrentUserId());
        return Result.success();
    }

    @Operation(summary = "审核驳回（待审核 → 草稿）")
    @PutMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id) {
        articleService.updateStatus(id, CommonConstants.ArticleStatus.DRAFT, SecurityUtil.getCurrentUserId());
        return Result.success();
    }
}
