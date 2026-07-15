package com.blog.modules.article.service.impl;

import com.blog.modules.article.entity.Article;
import com.blog.modules.article.mapper.ArticleMapper;
import com.blog.modules.article.mapper.ArticleTagMapper;
import com.blog.modules.article.mapper.CategoryMapper;
import com.blog.modules.article.mapper.TagMapper;
import com.blog.modules.article.vo.ArchiveVO;
import com.blog.modules.comment.service.CommentService;
import com.blog.modules.interact.service.LikeCollectService;
import com.blog.modules.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArticleServiceImplTest {

    @Mock
    private ArticleMapper articleMapper;
    @Mock
    private ArticleTagMapper articleTagMapper;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private TagMapper tagMapper;
    @Mock
    private UserService userService;
    @Mock
    private CommentService commentService;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private LikeCollectService likeCollectService;
    @InjectMocks
    private ArticleServiceImpl service;

    @Test
    void archives_groupsCountsByMonthAndAttachesArticles() {
        // 1) 计数下推 SQL：服务端按 年-月 聚合（GROUP BY）
        Map<String, Object> monthCount = new HashMap<>();
        monthCount.put("yr", 2024);
        monthCount.put("mo", 1);
        monthCount.put("cnt", 2);
        when(articleMapper.selectArchiveMonthCounts()).thenReturn(List.of(monthCount));

        // 2) 文章列表按 (status, publish_time) 拉取并挂到对应月份
        Article a1 = new Article();
        a1.setId(1L);
        a1.setPublishTime(LocalDateTime.of(2024, 1, 5, 0, 0));
        Article a2 = new Article();
        a2.setId(2L);
        a2.setPublishTime(LocalDateTime.of(2024, 1, 20, 0, 0));
        when(articleMapper.selectList(any())).thenReturn(List.of(a1, a2));

        List<ArchiveVO> result = service.archives();

        assertEquals(1, result.size());
        assertEquals(2, result.get(0).getCount());
        assertEquals(2, result.get(0).getArticles().size());
        verify(articleMapper).selectArchiveMonthCounts();
    }
}
