package com.blog.modules.stats.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.blog.modules.article.entity.Article;
import com.blog.modules.article.mapper.ArticleMapper;
import com.blog.modules.comment.entity.Comment;
import com.blog.modules.comment.mapper.CommentMapper;
import com.blog.modules.stats.service.DashboardService;
import com.blog.modules.user.entity.User;
import com.blog.modules.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final ArticleMapper articleMapper;
    private final CommentMapper commentMapper;
    private final UserMapper userMapper;
    private final StringRedisTemplate redisTemplate;

    @Override
    public Map<String, Object> dashboard() {
        Map<String, Object> m = new LinkedHashMap<>();

        long totalArticles = articleMapper.selectCount(new LambdaQueryWrapper<Article>().ne(Article::getStatus, 3));
        long published = articleMapper.selectCount(new LambdaQueryWrapper<Article>().eq(Article::getStatus, 1));
        long drafts = articleMapper.selectCount(new LambdaQueryWrapper<Article>().eq(Article::getStatus, 0));
        long pendingArticles = articleMapper.selectCount(new LambdaQueryWrapper<Article>().eq(Article::getStatus, 3));
        long totalComments = commentMapper.selectCount(null);
        long pendingComments = commentMapper.selectCount(new LambdaQueryWrapper<Comment>().eq(Comment::getStatus, 0));
        long totalUsers = userMapper.selectCount(new LambdaQueryWrapper<User>());

        m.put("totalArticles", totalArticles);
        m.put("publishedArticles", published);
        m.put("draftArticles", drafts);
        m.put("pendingArticles", pendingArticles);
        m.put("totalComments", totalComments);
        m.put("pendingComments", pendingComments);
        m.put("totalUsers", totalUsers);

        // 总浏览量：直接数据库 SUM，避免把整张文章表读进内存
        Object sumObj = articleMapper.selectObjs(
                new QueryWrapper<Article>().select("IFNULL(SUM(view_count),0)")).stream().findFirst().orElse(0L);
        long totalViews = (sumObj instanceof Number) ? ((Number) sumObj).longValue() : 0L;
        m.put("totalViews", totalViews);

        // 分类分布：GROUP BY 在数据库侧完成
        List<Map<String, Object>> catDist = new ArrayList<>();
        List<Map<String, Object>> raw = articleMapper.selectMaps(
                new QueryWrapper<Article>().select("category_id", "count(*) as count").ne("status", 3).groupBy("category_id"));
        for (Map<String, Object> row : raw) {
            Map<String, Object> mm = new LinkedHashMap<>();
            mm.put("categoryId", row.get("category_id"));
            mm.put("count", row.get("count"));
            catDist.add(mm);
        }
        m.put("categoryDistribution", catDist);

        // 趋势
        m.put("trend", recentTrend(7));

        return m;
    }

    @Override
    public List<Map<String, Object>> recentTrend(int days) {
        // 简化为按天统计 (使用文章创建时间)
        List<Map<String, Object>> result = new ArrayList<>();
        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = days - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", d.format(fmt));
            long articleCount = articleMapper.selectCount(new LambdaQueryWrapper<Article>()
                    .ne(Article::getStatus, 3)
                    .ge(Article::getCreateTime, d.atStartOfDay())
                    .lt(Article::getCreateTime, d.plusDays(1).atStartOfDay()));
            long commentCount = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                    .ge(Comment::getCreateTime, d.atStartOfDay())
                    .lt(Comment::getCreateTime, d.plusDays(1).atStartOfDay()));
            row.put("articles", articleCount);
            row.put("comments", commentCount);
            result.add(row);
        }
        return result;
    }
}
