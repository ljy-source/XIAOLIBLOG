package com.blog.modules.article.controller;

import com.blog.common.constant.CommonConstants;
import com.blog.common.result.PageResult;
import com.blog.common.result.Result;
import com.blog.modules.article.dto.ArticleQueryDTO;
import com.blog.modules.article.entity.Article;
import com.blog.modules.article.mapper.ArticleMapper;
import com.blog.modules.article.service.ArticleService;
import com.blog.modules.article.vo.ArchiveVO;
import com.blog.modules.article.vo.ArticleDetailVO;
import com.blog.modules.article.vo.ArticleVO;
import com.blog.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "文章前台")
@RestController
@RequestMapping("/api/v1/articles")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService articleService;
    private final ArticleMapper articleMapper;

    @Operation(summary = "文章分页列表 (公开)")
    @GetMapping
    public Result<PageResult<ArticleVO>> page(ArticleQueryDTO q) {
        return Result.success(articleService.page(q));
    }

    @Operation(summary = "文章详情 (公开)")
    @GetMapping("/{id}")
    public Result<ArticleDetailVO> get(@PathVariable Long id) {
        Long uid = SecurityUtil.getCurrentUserIdNullable();
        // 先查看文章是否存在及状态，对非已发布状态返回具体原因而非笼统 404
        Article raw = articleMapper.selectById(id);
        if (raw == null) {
            return Result.failWithCode("not_found", "文章不存在或已被删除");
        }
        int status = raw.getStatus();
        // 作者本人可预览自己尚未公开发布的内容（草稿 / 待审核），其他人/游客看到对应提示
        boolean isAuthor = uid != null && raw.getUserId() != null && raw.getUserId().equals(uid);
        if (status == CommonConstants.ArticleStatus.DRAFT) {
            if (!isAuthor) {
                return Result.failWithCode("draft", "文章仍在创作中，尚未发布");
            }
            ArticleDetailVO draftVo = articleService.getDetail(id, uid, false);
            draftVo.setPreview(true);
            return Result.success(draftVo);
        }
        if (status == CommonConstants.ArticleStatus.PENDING_REVIEW) {
            if (!isAuthor) {
                return Result.failWithCode("pending_review", "文章正在等待审核");
            }
            ArticleDetailVO pendingVo = articleService.getDetail(id, uid, false);
            pendingVo.setPreview(true);
            return Result.success(pendingVo);
        }
        if (status == CommonConstants.ArticleStatus.OFFLINE) {
            return Result.failWithCode("offline", "文章已下架");
        }
        return Result.success(articleService.getDetail(id, uid, true));
    }

    @Operation(summary = "热门文章")
    @GetMapping("/hot")
    public Result<List<ArticleVO>> hot(@RequestParam(defaultValue = "10") int limit) {
        return Result.success(articleService.listHot(limit));
    }

    @Operation(summary = "最新文章")
    @GetMapping("/latest")
    public Result<List<ArticleVO>> latest(@RequestParam(defaultValue = "10") int limit) {
        return Result.success(articleService.listLatest(limit));
    }

    @Operation(summary = "精华文章")
    @GetMapping("/featured")
    public Result<List<ArticleVO>> featured(@RequestParam(defaultValue = "10") int limit) {
        return Result.success(articleService.listFeatured(limit));
    }

    @Operation(summary = "相关推荐（标签共现）")
    @GetMapping("/{id}/related")
    public Result<List<ArticleVO>> related(@PathVariable Long id,
                                           @RequestParam(defaultValue = "5") int limit) {
        return Result.success(articleService.listRelated(id, limit));
    }

    @Operation(summary = "个性化推荐（猜你喜欢）")
    @GetMapping("/recommend")
    public Result<List<ArticleVO>> recommend(@RequestParam(defaultValue = "8") int limit) {
        Long uid = null;
        try {
            uid = SecurityUtil.getCurrentUserIdNullable();
        } catch (Exception ignored) {
        }
        return Result.success(articleService.listRecommend(uid, limit));
    }

    @Operation(summary = "归档")
    @GetMapping("/archives")
    public Result<List<ArchiveVO>> archives() {
        return Result.success(articleService.archives());
    }

    @Operation(summary = "概览统计")
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.success(articleService.overview());
    }
}
