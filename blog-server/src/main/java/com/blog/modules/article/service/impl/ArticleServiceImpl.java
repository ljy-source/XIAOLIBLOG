package com.blog.modules.article.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.constant.CommonConstants;
import com.blog.common.exception.BizException;
import com.blog.common.result.PageResult;
import com.blog.common.util.MarkdownUtil;
import com.blog.modules.article.dto.ArticleQueryDTO;
import com.blog.modules.article.dto.ArticleSaveDTO;
import com.blog.modules.article.entity.Article;
import com.blog.modules.article.entity.ArticleTag;
import com.blog.modules.article.entity.Category;
import com.blog.modules.article.entity.Tag;
import com.blog.modules.article.mapper.ArticleMapper;
import com.blog.modules.article.mapper.ArticleTagMapper;
import com.blog.modules.article.mapper.CategoryMapper;
import com.blog.modules.article.mapper.TagMapper;
import com.blog.modules.article.service.ArticleService;
import com.blog.modules.article.vo.ArchiveVO;
import com.blog.modules.article.vo.ArticleDetailVO;
import com.blog.modules.article.vo.ArticleVO;
import com.blog.modules.article.vo.TagVO;
import com.blog.modules.comment.service.CommentService;
import com.blog.modules.interact.entity.LikeCollect;
import com.blog.modules.interact.mapper.LikeCollectMapper;
import com.blog.modules.interact.service.LikeCollectService;
import com.blog.modules.user.entity.User;
import com.blog.modules.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.HashSet;
import java.util.Set;

import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleServiceImpl implements ArticleService {

    private final ArticleMapper articleMapper;
    private final ArticleTagMapper articleTagMapper;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;
    private final UserService userService;
    private final CommentService commentService;
    private final LikeCollectService likeCollectService;
    private final LikeCollectMapper likeCollectMapper;
    private final StringRedisTemplate redisTemplate;

    /** 前端「其他」分类的哨兵值（非合法自增ID，仅作标记） */
    private static final Long OTHER_CATEGORY_SENTINEL = -1L;
    private static final String OTHER_CATEGORY_NAME = "其他";

    @Override
    public ArticleDetailVO getDetail(Long id, Long currentUserId, boolean increaseView) {
        Article a = articleMapper.selectById(id);
        if (a == null) {
            throw BizException.notFound("文章不存在");
        }
        ArticleDetailVO vo = toDetailVO(a);

        User author = userService.getById(a.getUserId());
        if (author != null) {
            vo.setAuthorName(author.getNickname() != null ? author.getNickname() : author.getUsername());
            vo.setAuthorAvatar(author.getAvatar());
        }
        if (a.getCategoryId() != null) {
            Category c = categoryMapper.selectById(a.getCategoryId());
            if (c != null) vo.setCategoryName(c.getName());
        }
        vo.setAuthorId(a.getUserId());
        vo.setTags(getTagsByArticleId(id));

        // 上一篇 / 下一篇
        Article prev = articleMapper.selectOne(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, CommonConstants.ArticleStatus.PUBLISHED)
                .lt(Article::getId, id)
                .orderByDesc(Article::getId).last("LIMIT 1"));
        if (prev != null) {
            vo.setPrevId(prev.getId());
            vo.setPrevTitle(prev.getTitle());
        }
        Article next = articleMapper.selectOne(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, CommonConstants.ArticleStatus.PUBLISHED)
                .gt(Article::getId, id)
                .orderByAsc(Article::getId).last("LIMIT 1"));
        if (next != null) {
            vo.setNextId(next.getId());
            vo.setNextTitle(next.getTitle());
        }

        // 当前用户点赞/收藏状态
        if (currentUserId != null) {
            vo.setLiked(checkLikeOrCollect(currentUserId, id, CommonConstants.LikeCollectType.LIKE));
            vo.setCollected(checkLikeOrCollect(currentUserId, id, CommonConstants.LikeCollectType.COLLECT));
        } else {
            vo.setLiked(false);
            vo.setCollected(false);
        }

        if (increaseView) {
            increaseView(id);
        }
        return vo;
    }

    private boolean checkLikeOrCollect(Long uid, Long aid, int type) {
        return likeCollectService.exists(uid, aid, type);
    }

    @Override
    public PageResult<ArticleVO> page(ArticleQueryDTO q) {
        Page<Article> page = new Page<>(q.getPageNum(), q.getPageSize());
        LambdaQueryWrapper<Article> qw = new LambdaQueryWrapper<Article>()
                .and(StrUtil.isNotBlank(q.getKeyword()), w -> w
                        .like(Article::getTitle, q.getKeyword())
                        .or().like(Article::getSummary, q.getKeyword()))
                .eq(q.getCategoryId() != null, Article::getCategoryId, q.getCategoryId())
                .eq(q.getStatus() != null, Article::getStatus, q.getStatus())
                .eq(q.getUserId() != null, Article::getUserId, q.getUserId());
        if (q.getTagId() != null) {
            List<Long> aids = articleTagMapper.selectArticleIdsByTagId(q.getTagId());
            if (aids.isEmpty()) {
                return PageResult.empty(q.getPageNum(), q.getPageSize());
            }
            qw.in(Article::getId, aids);
        }
        // 排序
        if (StrUtil.isNotBlank(q.getOrderBy())) {
            switch (q.getOrderBy()) {
                case "view_count_desc" -> qw.orderByDesc(Article::getViewCount);
                case "like_count_desc" -> qw.orderByDesc(Article::getLikeCount);
                case "create_time_asc" -> qw.orderByAsc(Article::getCreateTime);
                default -> {
                    qw.orderByDesc(Article::getIsTop);
                    qw.orderByDesc(Article::getCreateTime);
                }
            }
        } else {
            qw.orderByDesc(Article::getIsTop);
            qw.orderByDesc(Article::getCreateTime);
        }
        Page<Article> res = articleMapper.selectPage(page, qw);
        return new PageResult<>(toVOList(res.getRecords()), res.getTotal(), res.getCurrent(), res.getSize());
    }

    @Override
    public List<ArticleVO> listHot(int limit) {
        Page<Article> p = articleMapper.selectPage(new Page<>(1, limit),
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, CommonConstants.ArticleStatus.PUBLISHED)
                        .orderByDesc(Article::getViewCount)
                        .orderByDesc(Article::getLikeCount));
        return toVOList(p.getRecords());
    }

    @Override
    public List<ArticleVO> listLatest(int limit) {
        Page<Article> p = articleMapper.selectPage(new Page<>(1, limit),
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, CommonConstants.ArticleStatus.PUBLISHED)
                        .orderByDesc(Article::getPublishTime));
        return toVOList(p.getRecords());
    }

    @Override
    public List<ArticleVO> listFeatured(int limit) {
        Page<Article> p = articleMapper.selectPage(new Page<>(1, limit),
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, CommonConstants.ArticleStatus.PUBLISHED)
                        .eq(Article::getIsFeatured, 1)
                        .orderByDesc(Article::getCreateTime));
        return toVOList(p.getRecords());
    }

    @Override
    public List<ArticleVO> listRelated(Long articleId, int limit) {
        List<Long> myTags = articleTagMapper.selectTagIdsByArticleId(articleId);
        if (myTags.isEmpty()) return Collections.emptyList();
        // 一次性批量查询这些标签关联的所有文章ID，内存统计共现标签数（消除逐标签 N+1）
        List<ArticleTag> tagRows = articleTagMapper.selectList(
                new LambdaQueryWrapper<ArticleTag>().in(ArticleTag::getTagId, myTags));
        Map<Long, Integer> scoreMap = new HashMap<>();
        for (ArticleTag at : tagRows) {
            if (at.getArticleId().equals(articleId)) continue;
            scoreMap.merge(at.getArticleId(), 1, Integer::sum);
        }
        if (scoreMap.isEmpty()) return Collections.emptyList();
        List<Long> candidates = new ArrayList<>(scoreMap.keySet());
        List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .in(Article::getId, candidates)
                .eq(Article::getStatus, CommonConstants.ArticleStatus.PUBLISHED));
        articles.sort((a, b) -> {
            int s = scoreMap.get(b.getId()).compareTo(scoreMap.get(a.getId()));
            if (s != 0) return s;
            return b.getPublishTime() != null && a.getPublishTime() != null
                    ? b.getPublishTime().compareTo(a.getPublishTime()) : 0;
        });
        int end = Math.min(limit, articles.size());
        return toVOList(articles.subList(0, end));
    }

    @Override
    public List<ArticleVO> listRecommend(Long userId, int limit) {
        if (userId == null) return listHot(limit);
        // 1) 用户互动文章（点赞 + 收藏）
        List<LikeCollect> interactions = likeCollectMapper.selectList(
                new LambdaQueryWrapper<LikeCollect>().eq(LikeCollect::getUserId, userId));
        if (interactions.isEmpty()) return listHot(limit);

        Set<Long> interactedIds = interactions.stream()
                .map(LikeCollect::getArticleId).collect(Collectors.toSet());

        // 2) 批量加载互动文章的标签，累计标签权重（消除逐文章 N+1）
        Map<Long, Integer> tagWeight = new HashMap<>();
        Map<Long, List<Long>> interactedTagMap = batchTagIds(interactedIds);
        for (List<Long> tids : interactedTagMap.values()) {
            for (Long t : tids) tagWeight.merge(t, 1, Integer::sum);
        }
        if (tagWeight.isEmpty()) return listHot(limit);

        // 3) 由高权重标签召回候选文章（仅查询相关标签，避免全表扫描），并限制召回规模
        Set<Long> candidateIds = new LinkedHashSet<>();
        List<Long> topTags = tagWeight.entrySet().stream()
                .sorted((e1, e2) -> Integer.compare(e2.getValue(), e1.getValue()))
                .limit(20)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        for (Long tagId : topTags) {
            List<Long> aids = articleTagMapper.selectArticleIdsByTagId(tagId);
            for (Long aid : aids) {
                if (!interactedIds.contains(aid)) candidateIds.add(aid);
            }
            if (candidateIds.size() >= limit * 10) break; // 召回上限保护，防止超大候选集
        }
        if (candidateIds.isEmpty()) return listHot(limit);

        // 4) 批量查询候选文章及其标签，打分排序（消除逐文章 N+1）
        List<Article> candidates = articleMapper.selectBatchIds(candidateIds);
        Map<Long, List<Long>> candidateTagMap = batchTagIds(candidateIds);
        List<Article> scored = new ArrayList<>();
        for (Article a : candidates) {
            List<Long> tags = candidateTagMap.getOrDefault(a.getId(), Collections.emptyList());
            int score = 0;
            for (Long t : tags) score += tagWeight.getOrDefault(t, 0);
            if (score > 0) scored.add(a);
        }
        scored.sort((a, b) -> {
            // 在「标签相关」的候选集中，按热度（浏览+点赞）排序
            int sa = (a.getViewCount() != null ? a.getViewCount() : 0) / 50
                    + (a.getLikeCount() != null ? a.getLikeCount() : 0) * 2;
            int sb = (b.getViewCount() != null ? b.getViewCount() : 0) / 50
                    + (b.getLikeCount() != null ? b.getLikeCount() : 0) * 2;
            if (sb != sa) return sb - sa;
            return b.getPublishTime() != null && a.getPublishTime() != null
                    ? b.getPublishTime().compareTo(a.getPublishTime()) : 0;
        });
        int end = Math.min(limit, scored.size());
        return toVOList(scored.subList(0, end));
    }

    /** 批量查询 文章ID -> 标签ID列表 映射，避免逐文章查标签的 N+1 */
    private Map<Long, List<Long>> batchTagIds(java.util.Collection<Long> articleIds) {
        Map<Long, List<Long>> map = new HashMap<>();
        if (articleIds == null || articleIds.isEmpty()) return map;
        List<ArticleTag> rows = articleTagMapper.selectList(
                new LambdaQueryWrapper<ArticleTag>().in(ArticleTag::getArticleId, articleIds));
        for (ArticleTag at : rows) {
            map.computeIfAbsent(at.getArticleId(), k -> new ArrayList<>()).add(at.getTagId());
        }
        return map;
    }

    /**
     * 解析前端传来的分类ID：
     * - null：不设置分类，直接返回 null
     * - 哨兵值 -1（「其他」）：按名称查找「其他」分类，不存在则自动创建后返回其真实ID
     * - 其它值：假定为已存在的合法分类ID，原样返回
     */
    private Long resolveCategoryId(Long requested) {
        if (requested == null) return null;
        if (OTHER_CATEGORY_SENTINEL.equals(requested)) {
            Category other = categoryMapper.selectOne(new LambdaQueryWrapper<Category>()
                    .eq(Category::getName, OTHER_CATEGORY_NAME));
            if (other == null) {
                other = new Category();
                other.setName(OTHER_CATEGORY_NAME);
                other.setDescription("未分类/其他");
                other.setParentId(0L);
                other.setSort(999);
                other.setArticleCount(0);
                categoryMapper.insert(other);
            }
            return other.getId();
        }
        return requested;
    }

    /**
     * 合并标签：已有 ID 原样保留，按名提供的新标签名如果库中不存在则自动创建，
     * 最终返回去重后的标签 ID 列表（用于关联文章与刷新计数）。
     */
    private List<Long> resolveTagIds(List<Long> existingIds, List<String> newNames) {
        Set<Long> ids = new LinkedHashSet<>();
        if (existingIds != null) {
            ids.addAll(existingIds);
        }
        if (newNames != null) {
            for (String raw : newNames) {
                if (raw == null) continue;
                String name = raw.trim();
                if (name.isEmpty()) continue;
                Tag t = tagMapper.selectOne(new LambdaQueryWrapper<Tag>().eq(Tag::getName, name));
                if (t == null) {
                    t = new Tag();
                    t.setName(name);
                    t.setDescription("");
                    t.setArticleCount(0);
                    tagMapper.insert(t);
                }
                ids.add(t.getId());
            }
        }
        return new ArrayList<>(ids);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"category:list", "tag:list", "article:overview"}, allEntries = true)
    public Long create(ArticleSaveDTO dto, Long userId) {
        Article a = new Article();
        a.setTitle(dto.getTitle());
        a.setSummary(dto.getSummary());
        a.setCoverImage(dto.getCoverImage());
        Long catId = resolveCategoryId(dto.getCategoryId());
        a.setCategoryId(catId);
        a.setUserId(userId);
        a.setStatus(dto.getStatus() == null ? CommonConstants.ArticleStatus.DRAFT : dto.getStatus());
        a.setIsTop(dto.getIsTop() == null ? 0 : dto.getIsTop());
        a.setIsFeatured(dto.getIsFeatured() == null ? 0 : dto.getIsFeatured());
        a.setViewCount(0);
        a.setLikeCount(0);
        a.setCommentCount(0);
        a.setCollectCount(0);

        // 处理帖子类型
        int type = dto.getType() != null ? dto.getType() : CommonConstants.ArticleType.TEXT;
        a.setType(type);

        // 根据类型处理内容
        if (type == CommonConstants.ArticleType.IMAGE) {
            // 图片帖子: 将图片列表存储为JSON
            if (dto.getImages() != null && !dto.getImages().isEmpty()) {
                a.setContent(cn.hutool.json.JSONUtil.toJsonStr(dto.getImages()));
                // 第一张图片作为封面
                if (dto.getCoverImage() == null && dto.getImages().get(0) != null) {
                    a.setCoverImage(dto.getImages().get(0));
                }
            }
            a.setHtmlContent("");
        } else if (type == CommonConstants.ArticleType.VIDEO) {
            // 视频帖子: content存储视频URL
            if (dto.getVideoUrl() != null) {
                a.setContent(dto.getVideoUrl());
            }
            a.setHtmlContent("");
        } else {
            // 文字帖子: 处理Markdown
            if (dto.getContent() != null) {
                a.setContent(dto.getContent());
                a.setHtmlContent(MarkdownUtil.renderHtml(dto.getContent()));
            }
        }

        if (a.getStatus() == CommonConstants.ArticleStatus.PUBLISHED) {
            a.setPublishTime(LocalDateTime.now());
        }
        articleMapper.insert(a);

        List<Long> finalTagIds = resolveTagIds(dto.getTagIds(), dto.getTagNames());
        if (!finalTagIds.isEmpty()) {
            saveArticleTags(a.getId(), finalTagIds);
            refreshTagCount(finalTagIds);
        }
        if (catId != null) {
            categoryMapper.update(null, new LambdaUpdateWrapper<Category>()
                    .eq(Category::getId, catId)
                    .setSql("article_count = article_count + 1"));
        }
        return a.getId();
    }

    @Override
    @Transactional
    @CacheEvict(value = {"category:list", "tag:list", "article:overview"}, allEntries = true)
    public void update(Long id, ArticleSaveDTO dto, Long userId) {
        Article a = articleMapper.selectById(id);
        if (a == null) throw BizException.notFound("文章不存在");
        boolean isAuthor = a.getUserId() != null && a.getUserId().equals(userId);

        a.setTitle(dto.getTitle());
        a.setSummary(dto.getSummary());
        a.setCoverImage(dto.getCoverImage());

        // 处理帖子类型
        int type = dto.getType() != null ? dto.getType() : CommonConstants.ArticleType.TEXT;
        a.setType(type);

        // 根据类型处理内容
        if (type == CommonConstants.ArticleType.IMAGE) {
            // 图片帖子: 将图片列表存储为JSON
            if (dto.getImages() != null && !dto.getImages().isEmpty()) {
                a.setContent(cn.hutool.json.JSONUtil.toJsonStr(dto.getImages()));
                // 第一张图片作为封面
                if (dto.getCoverImage() == null && dto.getImages().get(0) != null) {
                    a.setCoverImage(dto.getImages().get(0));
                }
            }
            a.setHtmlContent("");
        } else if (type == CommonConstants.ArticleType.VIDEO) {
            // 视频帖子: content存储视频URL
            if (dto.getVideoUrl() != null) {
                a.setContent(dto.getVideoUrl());
            }
            a.setHtmlContent("");
        } else {
            // 文字帖子: 处理Markdown
            if (dto.getContent() != null) {
                a.setContent(dto.getContent());
                a.setHtmlContent(MarkdownUtil.renderHtml(dto.getContent()));
            }
        }

        // 分类变化: 旧-1, 新+1
        Long newCatId = resolveCategoryId(dto.getCategoryId());
        if (newCatId != null && !newCatId.equals(a.getCategoryId())) {
            if (a.getCategoryId() != null) {
                categoryMapper.update(null, new LambdaUpdateWrapper<Category>()
                        .eq(Category::getId, a.getCategoryId())
                        .setSql("article_count = IF(article_count > 0, article_count - 1, 0)"));
            }
            categoryMapper.update(null, new LambdaUpdateWrapper<Category>()
                    .eq(Category::getId, newCatId)
                    .setSql("article_count = article_count + 1"));
            a.setCategoryId(newCatId);
        }
        if (dto.getStatus() != null) {
            if (dto.getStatus() == CommonConstants.ArticleStatus.PUBLISHED && a.getPublishTime() == null) {
                a.setPublishTime(LocalDateTime.now());
            }
            a.setStatus(dto.getStatus());
        }
        if (dto.getIsTop() != null) a.setIsTop(dto.getIsTop());
        if (dto.getIsFeatured() != null) a.setIsFeatured(dto.getIsFeatured());

        articleMapper.updateById(a);

        // 标签重建（合并已有 ID 与按名新建的标签）
        List<Long> finalTagIds = resolveTagIds(dto.getTagIds(), dto.getTagNames());
        List<Long> oldTagIds = articleTagMapper.selectTagIdsByArticleId(id);
        articleTagMapper.deleteByArticleId(id);
        if (!finalTagIds.isEmpty()) {
            saveArticleTags(id, finalTagIds);
            refreshTagCount(finalTagIds);
        }
        // 旧标签清理计数
        if (!oldTagIds.isEmpty()) {
            List<Long> removed = oldTagIds.stream().filter(t -> !finalTagIds.contains(t)).collect(Collectors.toList());
            if (!removed.isEmpty()) {
                refreshTagCount(removed);
            }
        }
    }

    @Override
    @Transactional
    @CacheEvict(value = {"category:list", "tag:list", "article:overview"}, allEntries = true)
    public void delete(Long id, Long userId) {
        Article a = articleMapper.selectById(id);
        if (a == null) throw BizException.notFound("文章不存在");
        articleMapper.deleteById(id);
        articleTagMapper.deleteByArticleId(id);
        // 级联删除该帖子的评论及其点赞，避免帖子删除后评论仍残留在「我的评论」
        commentService.deleteByArticle(id);
        // 级联清理点赞 / 收藏记录，避免「我的点赞/收藏」出现指向已删文章的脏数据
        likeCollectMapper.delete(new LambdaQueryWrapper<LikeCollect>()
                .eq(LikeCollect::getArticleId, id));
        if (a.getCategoryId() != null) {
            categoryMapper.update(null, new LambdaUpdateWrapper<Category>()
                    .eq(Category::getId, a.getCategoryId())
                    .setSql("article_count = IF(article_count > 0, article_count - 1, 0)"));
        }
    }

    @Override
    @CacheEvict(value = {"category:list", "tag:list", "article:overview"}, allEntries = true)
    public void updateStatus(Long id, Integer status, Long userId) {
        Article a = articleMapper.selectById(id);
        if (a == null) throw BizException.notFound("文章不存在");
        a.setStatus(status);
        if (status == CommonConstants.ArticleStatus.PUBLISHED && a.getPublishTime() == null) {
            a.setPublishTime(LocalDateTime.now());
        }
        // 审核驳回（从待审核→草稿）时清除发布时间
        if (status == CommonConstants.ArticleStatus.DRAFT && a.getPublishTime() != null && a.getStatus() == CommonConstants.ArticleStatus.PENDING_REVIEW) {
            a.setPublishTime(null);
        }
        articleMapper.updateById(a);
    }

    @Override
    @CacheEvict(value = "article:overview", allEntries = true)
    public void updateTopFeatured(Long id, Integer isTop, Integer isFeatured, Long userId) {
        Article a = articleMapper.selectById(id);
        if (a == null) throw BizException.notFound("文章不存在");
        if (isTop != null) a.setIsTop(isTop);
        if (isFeatured != null) a.setIsFeatured(isFeatured);
        articleMapper.updateById(a);
    }

    @Override
    public List<ArchiveVO> archives() {
        // 1) 服务端按 年-月 聚合计数（GROUP BY），避免把全表文章拉到内存逐条统计
        List<Map<String, Object>> monthCounts = articleMapper.selectArchiveMonthCounts();
        Map<String, ArchiveVO> map = new java.util.LinkedHashMap<>();
        for (Map<String, Object> c : monthCounts) {
            int y = ((Number) c.get("yr")).intValue();
            int m = ((Number) c.get("mo")).intValue();
            String key = y + "-" + String.format("%02d", m);
            ArchiveVO v = new ArchiveVO();
            v.setYear(y);
            v.setMonth(m);
            v.setCount(((Number) c.get("cnt")).intValue());
            v.setArticles(new ArrayList<>());
            map.put(key, v);
        }
        // 2) 文章列表只 select 归档展示所需字段（id/title/publish_time/create_time/category_id/user_id），
        //    避免把 content / html_content 等大字段全表拉进内存导致 OOM
        List<Article> all = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .select(Article::getId, Article::getTitle, Article::getPublishTime,
                        Article::getCreateTime, Article::getCategoryId, Article::getUserId)
                .eq(Article::getStatus, CommonConstants.ArticleStatus.PUBLISHED)
                .orderByDesc(Article::getPublishTime));
        for (Article a : all) {
            LocalDateTime t = a.getPublishTime() != null ? a.getPublishTime() : a.getCreateTime();
            String key = t.getYear() + "-" + String.format("%02d", t.getMonthValue());
            ArchiveVO arc = map.get(key);
            if (arc != null) {
                arc.getArticles().add(toVO(a));
            }
        }
        return new ArrayList<>(map.values());
    }

    @Override
    @Cacheable(value = "article:overview", key = "'overview'")
    public Map<String, Object> overview() {
        Map<String, Object> map = new HashMap<>();
        long total = articleMapper.selectCount(null);
        long published = articleMapper.selectCount(new LambdaQueryWrapper<Article>().eq(Article::getStatus, CommonConstants.ArticleStatus.PUBLISHED));
        long draft = articleMapper.selectCount(new LambdaQueryWrapper<Article>().eq(Article::getStatus, CommonConstants.ArticleStatus.DRAFT));
        long pendingReview = articleMapper.selectCount(new LambdaQueryWrapper<Article>().eq(Article::getStatus, CommonConstants.ArticleStatus.PENDING_REVIEW));
        // 首页站点概览只展示公开可见的已发布文章
        map.put("articleCount", published);
        map.put("total", total);
        map.put("published", published);
        map.put("draft", draft);
        map.put("pendingReview", pendingReview);
        // 分类 / 标签 / 总访问量
        map.put("categoryCount", categoryMapper.selectCount(null));
        map.put("tagCount", tagMapper.selectCount(null));
        Object sumObj = articleMapper.selectObjs(
                new QueryWrapper<Article>().select("IFNULL(SUM(view_count),0)")).stream().findFirst().orElse(0L);
        long totalViews = (sumObj instanceof Number) ? ((Number) sumObj).longValue() : 0L;
        map.put("totalViews", totalViews);
        return map;
    }

    @Override
    public void increaseView(Long id) {
        // 防刷：同一 IP / userId 对同一文章 1 小时内只计一次阅读量
        String viewer = resolveViewerKey();
        if (viewer != null) {
            String dedupKey = CommonConstants.CacheKey.ARTICLE_VIEW + "dedup:" + id + ":" + viewer;
            Boolean firstTime = redisTemplate.opsForValue()
                    .setIfAbsent(dedupKey, "1", java.time.Duration.ofHours(1));
            if (!Boolean.TRUE.equals(firstTime)) {
                return; // 1 小时内已计过，跳过
            }
        }
        String key = CommonConstants.CacheKey.ARTICLE_VIEW + id;
        redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, java.time.Duration.ofHours(2));
    }

    /**
     * 解析当前请求的浏览者标识（优先 userId，其次 IP）。
     * 无 request 上下文（如定时任务调用）时返回 null，退化为不去重。
     */
    private String resolveViewerKey() {
        try {
            jakarta.servlet.http.HttpServletRequest req = ((org.springframework.web.context.request.ServletRequestAttributes)
                    org.springframework.web.context.request.RequestContextHolder.currentRequestAttributes()).getRequest();
            Long uid = com.blog.security.SecurityUtil.getCurrentUserIdNullable();
            return uid != null ? "u" + uid : "ip" + (req.getRemoteAddr() != null ? req.getRemoteAddr() : "unknown");
        } catch (Exception e) {
            return null;
        }
    }

    /** 定时落库 */
    @Scheduled(fixedDelay = 5 * 60 * 1000L)
    public void flushViewCount() {
        try {
            // 使用 SCAN 游标遍历，避免 KEYS 在生产环境阻塞 Redis 主线程
            Set<String> keys = new HashSet<>();
            String pattern = CommonConstants.CacheKey.ARTICLE_VIEW + "*";
            redisTemplate.execute((RedisCallback<Void>) connection -> {
                ScanOptions options = ScanOptions.scanOptions().match(pattern).count(200).build();
                Cursor<byte[]> cursor = connection.scan(options);
                try {
                    while (cursor.hasNext()) {
                        keys.add(new String(cursor.next(), java.nio.charset.StandardCharsets.UTF_8));
                    }
                } catch (Exception e) {
                    throw new RuntimeException("扫描阅读量键失败", e);
                } finally {
                    try {
                        cursor.close();
                    } catch (Exception ignored) {
                        // 关闭游标失败不影响主流程
                    }
                }
                return null;
            });
            if (keys.isEmpty()) return;
            for (String key : keys) {
                String s = redisTemplate.opsForValue().get(key);
                if (s == null) continue;
                Long id = Long.parseLong(key.substring(CommonConstants.CacheKey.ARTICLE_VIEW.length()));
                long add = Long.parseLong(s);
                if (add > 0) {
                    articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                            .eq(Article::getId, id)
                            .setSql("view_count = view_count + " + add));
                    redisTemplate.delete(key);
                }
            }
        } catch (Exception e) {
            log.warn("阅读量落库失败: {}", e.getMessage());
        }
    }

    private void saveArticleTags(Long articleId, List<Long> tagIds) {
        for (Long tid : tagIds) {
            ArticleTag at = new ArticleTag();
            at.setArticleId(articleId);
            at.setTagId(tid);
            articleTagMapper.insert(at);
        }
    }

    private void refreshTagCount(List<Long> tagIds) {
        for (Long tid : tagIds) {
            List<Long> aids = articleTagMapper.selectArticleIdsByTagId(tid);
            Long cnt = aids.isEmpty()
                    ? 0L
                    : articleMapper.selectCount(new LambdaQueryWrapper<Article>()
                            .in(Article::getId, aids)
                            .eq(Article::getStatus, CommonConstants.ArticleStatus.PUBLISHED));
            tagMapper.update(null, new LambdaUpdateWrapper<Tag>()
                    .eq(Tag::getId, tid)
                    .set(Tag::getArticleCount, cnt == null ? 0 : cnt.intValue()));
        }
    }

    private List<TagVO> getTagsByArticleId(Long articleId) {
        List<Long> tids = articleTagMapper.selectTagIdsByArticleId(articleId);
        if (tids.isEmpty()) return Collections.emptyList();
        List<Tag> tags = tagMapper.selectBatchIds(tids);
        return tags.stream().map(t -> {
            TagVO v = new TagVO();
            BeanUtil.copyProperties(t, v);
            return v;
        }).collect(Collectors.toList());
    }

    private List<ArticleVO> toVOList(List<Article> list) {
        if (list == null || list.isEmpty()) return Collections.emptyList();
        // 批量填充作者/分类/标签
        Set<Long> userIds = list.stream().map(Article::getUserId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Set<Long> catIds = list.stream().map(Article::getCategoryId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> userMap = new HashMap<>();
        for (Long uid : userIds) {
            User u = userService.getById(uid);
            if (u != null) userMap.put(uid, u);
        }
        Map<Long, String> catMap = new HashMap<>();
        if (!catIds.isEmpty()) {
            List<Category> cats = categoryMapper.selectBatchIds(catIds);
            for (Category c : cats) catMap.put(c.getId(), c.getName());
        }
        Map<Long, List<TagVO>> tagMap = new HashMap<>();
        for (Article a : list) {
            tagMap.computeIfAbsent(a.getId(), k -> getTagsByArticleId(a.getId()));
        }
        // 批量统计点赞/收藏真实人数，避免使用文章表冗余字段(可能与 like_collect 不同步)
        Map<Long, Integer> likeMapTmp = Collections.emptyMap();
        Map<Long, Integer> collectMapTmp = Collections.emptyMap();
        if (!list.isEmpty()) {
            List<Long> ids = list.stream().map(Article::getId).collect(Collectors.toList());
            likeMapTmp = likeCollectService.countMap(ids, CommonConstants.LikeCollectType.LIKE);
            collectMapTmp = likeCollectService.countMap(ids, CommonConstants.LikeCollectType.COLLECT);
        }
        // lambda 中引用需为 effectively final, 这里固定为 final 副本
        final Map<Long, Integer> likeMap = likeMapTmp;
        final Map<Long, Integer> collectMap = collectMapTmp;
        return list.stream().map(a -> {
            ArticleVO vo = toVO(a);
            User u = userMap.get(a.getUserId());
            if (u != null) {
                vo.setAuthorName(u.getNickname() != null ? u.getNickname() : u.getUsername());
                vo.setAuthorAvatar(u.getAvatar());
            }
            if (a.getCategoryId() != null) {
                vo.setCategoryName(catMap.get(a.getCategoryId()));
            }
            vo.setTags(tagMap.getOrDefault(a.getId(), Collections.emptyList()));
            vo.setLikeCount(likeMap.getOrDefault(a.getId(), 0));
            vo.setCollectCount(collectMap.getOrDefault(a.getId(), 0));
            return vo;
        }).collect(Collectors.toList());
    }

    private ArticleVO toVO(Article a) {
        if (a == null) return null;
        ArticleVO vo = new ArticleVO();
        BeanUtil.copyProperties(a, vo, "content", "htmlContent");
        return vo;
    }

    private ArticleDetailVO toDetailVO(Article a) {
        ArticleVO base = toVO(a);
        ArticleDetailVO vo = new ArticleDetailVO();
        BeanUtil.copyProperties(base, vo);

        // 根据类型解析内容
        int type = a.getType() != null ? a.getType() : CommonConstants.ArticleType.TEXT;
        if (type == CommonConstants.ArticleType.IMAGE) {
            // 图片帖子: 解析图片列表
            if (a.getContent() != null) {
                try {
                    List<String> images = cn.hutool.json.JSONUtil.toList(a.getContent(), String.class);
                    vo.setImages(images);
                } catch (Exception e) {
                    vo.setImages(Collections.emptyList());
                }
            }
            vo.setContent(null);
            vo.setHtmlContent(null);
        } else if (type == CommonConstants.ArticleType.VIDEO) {
            // 视频帖子: content是视频URL
            vo.setVideoUrl(a.getContent());
            vo.setContent(null);
            vo.setHtmlContent(null);
        } else {
            // 文字帖子
            vo.setContent(a.getContent());
            vo.setHtmlContent(a.getHtmlContent());
        }
        // 点赞/收藏人数以 blog_like_collect 真实记录为准
        vo.setLikeCount(likeCollectService.countByArticle(a.getId(), CommonConstants.LikeCollectType.LIKE));
        vo.setCollectCount(likeCollectService.countByArticle(a.getId(), CommonConstants.LikeCollectType.COLLECT));
        return vo;
    }
}
