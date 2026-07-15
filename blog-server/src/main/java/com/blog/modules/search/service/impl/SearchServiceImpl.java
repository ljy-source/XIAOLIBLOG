package com.blog.modules.search.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.result.PageResult;
import com.blog.modules.article.entity.Article;
import com.blog.modules.article.entity.Category;
import com.blog.modules.article.mapper.ArticleMapper;
import com.blog.modules.article.mapper.ArticleTagMapper;
import com.blog.modules.article.mapper.CategoryMapper;
import com.blog.modules.article.service.ArticleService;
import com.blog.modules.article.vo.ArticleVO;
import com.blog.modules.search.dto.SearchQueryDTO;
import com.blog.modules.search.service.SearchService;
import com.blog.modules.user.entity.User;
import com.blog.modules.user.mapper.UserMapper;
import com.blog.modules.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 搜索服务 - 当前使用 MySQL LIKE 实现 (ES 接入后可平滑替换)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private final ArticleMapper articleMapper;
    private final ArticleTagMapper articleTagMapper;
    private final CategoryMapper categoryMapper;
    private final ArticleService articleService;
    private final UserService userService;
    private final UserMapper userMapper;

    @Value("${blog.search.fallback-mysql:true}")
    private boolean fallbackMysql;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public PageResult<ArticleVO> search(SearchQueryDTO q) {
        int pageNum = (int) q.getPageNum();
        int pageSize = (int) q.getPageSize();
        String keyword = q.getKeyword();

        if (StrUtil.isBlank(keyword)
                && q.getCategoryId() == null
                && q.getTagId() == null
                && q.getOrderBy() == null
                && q.getStartTime() == null
                && q.getEndTime() == null) {
            // 无任何条件：返回空，避免无意义的全表扫描（首页/分类/标签页有各自专用接口）
            return PageResult.empty(pageNum, pageSize);
        }

        String kw = StrUtil.isNotBlank(keyword)
                ? (keyword.length() > 100 ? keyword.substring(0, 100) : keyword)
                : null;
        // 安全: 转义 LIKE 通配符；声明为 final 以供 lambda 引用
        final String safe = kw == null ? null : kw.replace("%", "\\%").replace("_", "\\_");

        LambdaQueryWrapper<Article> qw = new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, 1);

        // 关键词：标题/摘要/正文 全文匹配（仅在有关键词时附加）
        if (safe != null) {
            qw.and(w -> w.like(Article::getTitle, safe)
                    .or().like(Article::getSummary, safe)
                    .or().like(Article::getContent, safe));
        }

        // 分类筛选
        qw.eq(q.getCategoryId() != null, Article::getCategoryId, q.getCategoryId());

        // 标签筛选（关联表 IN 子查询）
        if (q.getTagId() != null) {
            List<Long> aids = articleTagMapper.selectArticleIdsByTagId(q.getTagId());
            if (aids.isEmpty()) {
                return PageResult.empty(pageNum, pageSize);
            }
            qw.in(Article::getId, aids);
        }

        // 时间范围
        if (StrUtil.isNotBlank(q.getStartTime())) {
            LocalDateTime start = LocalDate.parse(q.getStartTime(), DATE_FMT).atStartOfDay();
            qw.ge(Article::getPublishTime, start);
        }
        if (StrUtil.isNotBlank(q.getEndTime())) {
            LocalDateTime end = LocalDate.parse(q.getEndTime(), DATE_FMT).atTime(23, 59, 59);
            qw.le(Article::getPublishTime, end);
        }

        // 排序：搜索默认按匹配相关度近似（置顶 > 创建时间）；指定排序时优先用指定排序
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

        Page<Article> p = articleMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        return new PageResult<>(toVOList(p.getRecords()), p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public List<String> suggest(String keyword, int limit) {
        if (StrUtil.isBlank(keyword)) return Collections.emptyList();
        String safe = keyword.replace("%", "\\%").replace("_", "\\_");
        List<Article> list = articleMapper.selectPage(new Page<>(1, limit),
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, 1)
                        .like(Article::getTitle, safe)
                        .orderByDesc(Article::getViewCount))
                .getRecords();
        return list.stream().map(Article::getTitle).collect(Collectors.toList());
    }

    private List<ArticleVO> toVOList(List<Article> list) {
        if (list == null || list.isEmpty()) return Collections.emptyList();
        Set<Long> userIds = list.stream().map(Article::getUserId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Set<Long> catIds = list.stream().map(Article::getCategoryId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            // 批量查询作者，消除逐文章 getById 的 N+1
            List<User> users = userMapper.selectBatchIds(new ArrayList<>(userIds));
            for (User u : users) {
                userMap.put(u.getId(), u.getNickname() != null ? u.getNickname() : u.getUsername());
            }
        }
        Map<Long, String> catMap = new HashMap<>();
        if (!catIds.isEmpty()) {
            List<Category> cats = categoryMapper.selectBatchIds(catIds);
            cats.forEach(c -> catMap.put(c.getId(), c.getName()));
        }
        return list.stream().map(a -> {
            ArticleVO vo = new ArticleVO();
            cn.hutool.core.bean.BeanUtil.copyProperties(a, vo, "content", "htmlContent");
            vo.setAuthorName(userMap.get(a.getUserId()));
            vo.setCategoryName(catMap.get(a.getCategoryId()));
            return vo;
        }).collect(Collectors.toList());
    }
}
