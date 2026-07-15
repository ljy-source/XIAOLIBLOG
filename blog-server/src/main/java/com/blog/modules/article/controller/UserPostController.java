package com.blog.modules.article.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.constant.CommonConstants;
import com.blog.common.result.PageResult;
import com.blog.common.result.Result;
import com.blog.modules.article.dto.ArticleQueryDTO;
import com.blog.modules.article.dto.ArticleSaveDTO;
import com.blog.modules.article.entity.Article;
import com.blog.modules.article.mapper.ArticleMapper;
import com.blog.modules.article.service.ArticleService;
import com.blog.modules.article.vo.ArticleDetailVO;
import com.blog.modules.article.vo.ArticleVO;
import com.blog.modules.comment.entity.Comment;
import com.blog.modules.comment.entity.CommentLike;
import com.blog.modules.comment.mapper.CommentMapper;
import com.blog.modules.comment.mapper.CommentLikeMapper;
import com.blog.modules.comment.vo.CommentLikeVO;
import com.blog.modules.interact.entity.LikeCollect;
import com.blog.modules.interact.mapper.LikeCollectMapper;
import com.blog.modules.site.service.SiteService;
import com.blog.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户帖子控制器 - 普通用户发帖和个人中心
 */
@Tag(name = "用户帖子")
@RestController
@RequestMapping("/api/v1/user/posts")
@RequiredArgsConstructor
public class UserPostController {

    private final ArticleService articleService;
    private final ArticleMapper articleMapper;
    private final LikeCollectMapper likeCollectMapper;
    private final CommentMapper commentMapper;
    private final CommentLikeMapper commentLikeMapper;
    private final SiteService siteService;

    @Operation(summary = "发帖")
    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody ArticleSaveDTO dto) {
        // UGC 审核：读取站点配置 article.audit，开启时普通用户发帖（含显式“发布”意图）进入待审核(3)，
        // 仅草稿(0)保持草稿；管理员与关闭审核时直接发布(1)。发布意图以“非草稿即视为发布”判定，
        // 因此即使前端显式传 status=1，普通用户在审核开启时仍会被置为待审核，避免绕过审核。
        Map<String, String> siteCfg = siteService.getConfigMap();
        boolean auditEnabled = "1".equals(siteCfg.get("article.audit"));
        boolean isAdmin = SecurityUtil.isAdmin();
        int desired = (dto.getStatus() == null)
                ? CommonConstants.ArticleStatus.PUBLISHED
                : dto.getStatus();
        if (auditEnabled && !isAdmin && desired == CommonConstants.ArticleStatus.PUBLISHED) {
            desired = CommonConstants.ArticleStatus.PENDING_REVIEW;
        }
        dto.setStatus(desired);
        dto.setIsTop(0);
        dto.setIsFeatured(0);
        // 默认为纯文字类型
        if (dto.getType() == null) {
            dto.setType(CommonConstants.ArticleType.TEXT);
        }
        Long articleId = articleService.create(dto, SecurityUtil.getCurrentUserId());
        Map<String, Object> result = new HashMap<>();
        result.put("id", articleId);
        result.put("status", dto.getStatus());
        return Result.success(result);
    }

    @Operation(summary = "更新帖子")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ArticleSaveDTO dto) {
        Long uid = SecurityUtil.getCurrentUserId();
        Article article = articleMapper.selectById(id);
        if (article == null) {
            return Result.fail("帖子不存在");
        }
        if (!article.getUserId().equals(uid)) {
            return Result.fail("只能修改自己的帖子");
        }
        // UGC 审核：审核开启且非管理员时，将“重新发布”改为再次进入待审核，避免绕过审核
        if (dto.getStatus() != null) {
            Map<String, String> siteCfg = siteService.getConfigMap();
            boolean auditEnabled = "1".equals(siteCfg.get("article.audit"));
            boolean isAdmin = SecurityUtil.isAdmin();
            if (auditEnabled && !isAdmin
                    && dto.getStatus() == CommonConstants.ArticleStatus.PUBLISHED) {
                dto.setStatus(CommonConstants.ArticleStatus.PENDING_REVIEW);
            }
        }
        dto.setIsTop(0);
        dto.setIsFeatured(0);
        articleService.update(id, dto, uid);
        return Result.success();
    }

    @Operation(summary = "删除帖子")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Long uid = SecurityUtil.getCurrentUserId();
        Article article = articleMapper.selectById(id);
        if (article == null) {
            return Result.fail("帖子不存在");
        }
        if (!article.getUserId().equals(uid)) {
            return Result.fail("只能删除自己的帖子");
        }
        articleService.delete(id, uid);
        return Result.success();
    }

    @Operation(summary = "我的帖子列表")
    @Transactional(readOnly = true)
    @GetMapping("/my")
    public Result<PageResult<ArticleVO>> myPosts(ArticleQueryDTO q) {
        q.setUserId(SecurityUtil.getCurrentUserId());
        return Result.success(articleService.page(q));
    }

    @Operation(summary = "我的帖子详情")
    @Transactional(readOnly = true)
    @GetMapping("/my/{id}")
    public Result<ArticleDetailVO> myPostDetail(@PathVariable Long id) {
        Long uid = SecurityUtil.getCurrentUserId();
        Article article = articleMapper.selectById(id);
        if (article == null) {
            return Result.fail("帖子不存在");
        }
        if (!article.getUserId().equals(uid)) {
            return Result.fail("只能查看自己的帖子详情");
        }
        return Result.success(articleService.getDetail(id, uid, false));
    }

    @Operation(summary = "我的点赞列表")
    @Transactional(readOnly = true)
    @GetMapping("/likes")
    public Result<PageResult<ArticleVO>> myLikes(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        Long uid = SecurityUtil.getCurrentUserId();
        // 查询点赞的文章ID列表
        Page<LikeCollect> lcPage = likeCollectMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<LikeCollect>()
                        .eq(LikeCollect::getUserId, uid)
                        .eq(LikeCollect::getType, CommonConstants.LikeCollectType.LIKE)
                        .orderByDesc(LikeCollect::getId)
        );
        if (lcPage.getRecords().isEmpty()) {
            return Result.success(PageResult.empty(pageNum, pageSize));
        }
        List<Long> articleIds = lcPage.getRecords().stream()
                .map(LikeCollect::getArticleId)
                .collect(Collectors.toList());
        // 查询文章
        List<Article> articles = articleMapper.selectBatchIds(articleIds);
        Map<Long, Article> articleMap = articles.stream()
                .collect(Collectors.toMap(Article::getId, a -> a));
        // 按点赞顺序返回（批量聚合点赞/收藏数，消除 N+1）
        Map<Long, Integer> likeCountMap = likeCollectCountMap(new ArrayList<>(articleMap.keySet()), CommonConstants.LikeCollectType.LIKE);
        Map<Long, Integer> collectCountMap = likeCollectCountMap(new ArrayList<>(articleMap.keySet()), CommonConstants.LikeCollectType.COLLECT);
        List<ArticleVO> voList = buildArticleVOList(lcPage.getRecords(), articleMap, likeCountMap, collectCountMap);
        // total 以实际返回为准（可能有关联文章已删除的脏记录）
        long actualTotal = voList.size();
        return Result.success(new PageResult<>(voList, actualTotal, lcPage.getCurrent(), lcPage.getSize()));
    }

    @Operation(summary = "我点赞的评论列表")
    @Transactional(readOnly = true)
    @GetMapping("/comment-likes")
    public Result<PageResult<CommentLikeVO>> myCommentLikes(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        Long uid = SecurityUtil.getCurrentUserId();
        Page<CommentLike> clPage = commentLikeMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<CommentLike>()
                        .eq(CommentLike::getUserId, uid)
                        .orderByDesc(CommentLike::getId)
        );
        if (clPage.getRecords().isEmpty()) {
            return Result.success(PageResult.empty(pageNum, pageSize));
        }
        // 批量查评论
        List<Long> commentIds = clPage.getRecords().stream()
                .map(CommentLike::getCommentId).collect(Collectors.toList());
        List<Comment> comments = commentMapper.selectBatchIds(commentIds);
        Map<Long, Comment> commentMap = comments.stream()
                .collect(Collectors.toMap(Comment::getId, c -> c, (a, b) -> a));
        // 批量查所属文章
        List<Long> articleIds = comments.stream()
                .map(Comment::getArticleId).distinct().collect(Collectors.toList());
        List<Article> articles = articleMapper.selectBatchIds(articleIds);
        Map<Long, Article> articleMap = articles.stream()
                .collect(Collectors.toMap(Article::getId, a -> a, (a, b) -> a));
        // 按点赞顺序组装
        List<CommentLikeVO> voList = new ArrayList<>();
        for (CommentLike cl : clPage.getRecords()) {
            Comment c = commentMap.get(cl.getCommentId());
            if (c == null) continue;
            CommentLikeVO vo = new CommentLikeVO();
            vo.setCommentId(c.getId());
            vo.setContent(c.getContent());
            vo.setArticleId(c.getArticleId());
            vo.setLikeTime(cl.getCreateTime());
            Article a = articleMap.get(c.getArticleId());
            if (a != null) {
                vo.setArticleTitle(a.getTitle());
                vo.setArticleCover(a.getCoverImage());
            }
            voList.add(vo);
        }
        return Result.success(new PageResult<>(voList, clPage.getTotal(), clPage.getCurrent(), clPage.getSize()));
    }

    @Operation(summary = "我的收藏列表")
    @Transactional(readOnly = true)
    @GetMapping("/collects")
    public Result<PageResult<ArticleVO>> myCollects(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        Long uid = SecurityUtil.getCurrentUserId();
        // 查询收藏的文章ID列表
        Page<LikeCollect> lcPage = likeCollectMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<LikeCollect>()
                        .eq(LikeCollect::getUserId, uid)
                        .eq(LikeCollect::getType, CommonConstants.LikeCollectType.COLLECT)
                        .orderByDesc(LikeCollect::getId)
        );
        if (lcPage.getRecords().isEmpty()) {
            return Result.success(PageResult.empty(pageNum, pageSize));
        }
        List<Long> articleIds = lcPage.getRecords().stream()
                .map(LikeCollect::getArticleId)
                .collect(Collectors.toList());
        // 查询文章
        List<Article> articles = articleMapper.selectBatchIds(articleIds);
        Map<Long, Article> articleMap = articles.stream()
                .collect(Collectors.toMap(Article::getId, a -> a));
        // 按收藏顺序返回（批量聚合点赞/收藏数，消除 N+1）
        Map<Long, Integer> likeCountMap = likeCollectCountMap(new ArrayList<>(articleMap.keySet()), CommonConstants.LikeCollectType.LIKE);
        Map<Long, Integer> collectCountMap = likeCollectCountMap(new ArrayList<>(articleMap.keySet()), CommonConstants.LikeCollectType.COLLECT);
        List<ArticleVO> voList = buildArticleVOList(lcPage.getRecords(), articleMap, likeCountMap, collectCountMap);
        long actualTotal = voList.size();
        return Result.success(new PageResult<>(voList, actualTotal, lcPage.getCurrent(), lcPage.getSize()));
    }

    /** 批量聚合某批文章的点赞/收藏数，避免逐条 count 的 N+1 查询 */
    private Map<Long, Integer> likeCollectCountMap(List<Long> articleIds, int type) {
        if (articleIds == null || articleIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Map<String, Object>> rows = likeCollectMapper.countByArticlesAndType(articleIds, type);
        Map<Long, Integer> map = new HashMap<>(rows.size());
        for (Map<String, Object> r : rows) {
            Object aid = r.get("articleId");
            Object cnt = r.get("cnt");
            long id = aid instanceof Number ? ((Number) aid).longValue() : Long.parseLong(String.valueOf(aid));
            int c = cnt instanceof Number ? ((Number) cnt).intValue() : 0;
            map.put(id, c);
        }
        return map;
    }

    /** 将点赞/收藏记录批量组装为 ArticleVO（myLikes / myCollects 共用，消除重复拼装） */
    private List<ArticleVO> buildArticleVOList(
            List<LikeCollect> records,
            Map<Long, Article> articleMap,
            Map<Long, Integer> likeCountMap,
            Map<Long, Integer> collectCountMap) {
        List<ArticleVO> voList = new ArrayList<>();
        for (LikeCollect lc : records) {
            Article a = articleMap.get(lc.getArticleId());
            if (a != null) {
                ArticleVO vo = new ArticleVO();
                vo.setId(a.getId());
                vo.setTitle(a.getTitle());
                vo.setSummary(a.getSummary());
                vo.setCoverImage(a.getCoverImage());
                vo.setType(a.getType());
                vo.setStatus(a.getStatus());
                vo.setViewCount(a.getViewCount());
                vo.setLikeCount(likeCountMap.getOrDefault(a.getId(), 0));
                vo.setCommentCount(a.getCommentCount());
                vo.setCollectCount(collectCountMap.getOrDefault(a.getId(), 0));
                vo.setCreateTime(a.getCreateTime());
                vo.setPublishTime(a.getPublishTime());
                voList.add(vo);
            }
        }
        return voList;
    }

    @Operation(summary = "我的评论列表")
    @Transactional(readOnly = true)
    @GetMapping("/comments")
    public Result<PageResult<Map<String, Object>>> myComments(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        Long uid = SecurityUtil.getCurrentUserId();
        // 查询用户的评论
        Page<Comment> cPage = commentMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getUserId, uid)
                        .orderByDesc(Comment::getCreateTime)
        );
        if (cPage.getRecords().isEmpty()) {
            return Result.success(PageResult.empty(pageNum, pageSize));
        }
        // 查询评论对应的文章
        List<Long> articleIds = cPage.getRecords().stream()
                .map(Comment::getArticleId)
                .distinct()
                .collect(Collectors.toList());
        List<Article> articles = articleMapper.selectBatchIds(articleIds);
        Map<Long, Article> articleMap = articles.stream()
                .collect(Collectors.toMap(Article::getId, a -> a));
        // 组装结果
        List<Map<String, Object>> resultList = new ArrayList<>();
        for (Comment c : cPage.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("commentId", c.getId());
            item.put("content", c.getContent());
            item.put("likeCount", c.getLikeCount());
            item.put("createTime", c.getCreateTime());
            Article a = articleMap.get(c.getArticleId());
            if (a != null) {
                item.put("articleId", a.getId());
                item.put("articleTitle", a.getTitle());
                item.put("articleCover", a.getCoverImage());
            }
            resultList.add(item);
        }
        return Result.success(new PageResult<>(resultList, cPage.getTotal(), cPage.getCurrent(), cPage.getSize()));
    }

    @Operation(summary = "个人统计")
    @Transactional(readOnly = true)
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        Long uid = SecurityUtil.getCurrentUserId();
        Map<String, Object> stats = new HashMap<>();
        // 帖子数量
        stats.put("postCount", articleMapper.selectCount(
                new LambdaQueryWrapper<Article>().eq(Article::getUserId, uid)));
        // 点赞数量（文章点赞 + 评论点赞，排除已删除文章的脏记录）
        List<Long> likedArticleIds = likeCollectMapper.selectList(
                new LambdaQueryWrapper<LikeCollect>()
                        .eq(LikeCollect::getUserId, uid)
                        .eq(LikeCollect::getType, CommonConstants.LikeCollectType.LIKE)
        ).stream().map(LikeCollect::getArticleId).distinct().collect(Collectors.toList());
        long articleLikeCount = 0;
        if (!likedArticleIds.isEmpty()) {
            Set<Long> existingIds = articleMapper.selectBatchIds(likedArticleIds).stream()
                    .map(Article::getId).collect(Collectors.toSet());
            if (!existingIds.isEmpty()) {
                articleLikeCount = likeCollectMapper.selectCount(
                        new LambdaQueryWrapper<LikeCollect>()
                                .eq(LikeCollect::getUserId, uid)
                                .eq(LikeCollect::getType, CommonConstants.LikeCollectType.LIKE)
                                .in(LikeCollect::getArticleId, existingIds));
            }
        }
        long commentLikeCount = commentLikeMapper.selectCount(
                new LambdaQueryWrapper<CommentLike>().eq(CommentLike::getUserId, uid));
        stats.put("likeCount", articleLikeCount + commentLikeCount);
        // 收藏数量（同样排除已删除文章的脏记录）
        List<Long> collectedArticleIds = likeCollectMapper.selectList(
                new LambdaQueryWrapper<LikeCollect>()
                        .eq(LikeCollect::getUserId, uid)
                        .eq(LikeCollect::getType, CommonConstants.LikeCollectType.COLLECT)
        ).stream().map(LikeCollect::getArticleId).distinct().collect(Collectors.toList());
        long collectCount = 0;
        if (!collectedArticleIds.isEmpty()) {
            Set<Long> existingCollectIds = articleMapper.selectBatchIds(collectedArticleIds).stream()
                    .map(Article::getId).collect(Collectors.toSet());
            if (!existingCollectIds.isEmpty()) {
                collectCount = likeCollectMapper.selectCount(
                        new LambdaQueryWrapper<LikeCollect>()
                                .eq(LikeCollect::getUserId, uid)
                                .eq(LikeCollect::getType, CommonConstants.LikeCollectType.COLLECT)
                                .in(LikeCollect::getArticleId, existingCollectIds));
            }
        }
        stats.put("collectCount", collectCount);
        // 评论数量
        stats.put("commentCount", commentMapper.selectCount(
                new LambdaQueryWrapper<Comment>().eq(Comment::getUserId, uid)));
        return Result.success(stats);
    }
}