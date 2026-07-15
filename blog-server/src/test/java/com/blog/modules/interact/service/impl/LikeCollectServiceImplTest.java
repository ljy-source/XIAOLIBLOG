package com.blog.modules.interact.service.impl;

import com.blog.common.exception.BizException;
import com.blog.modules.article.entity.Article;
import com.blog.modules.article.mapper.ArticleMapper;
import com.blog.modules.interact.entity.LikeCollect;
import com.blog.modules.interact.mapper.LikeCollectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;

@ExtendWith(MockitoExtension.class)
class LikeCollectServiceImplTest {

    @Mock
    private LikeCollectMapper likeCollectMapper;
    @Mock
    private ArticleMapper articleMapper;
    @InjectMocks
    private LikeCollectServiceImpl service;

    @Test
    void toggle_insertsAndIncrements_whenNotExisting() {
        when(articleMapper.selectById(10L)).thenReturn(new Article());
        when(likeCollectMapper.selectOne(any())).thenReturn(null);

        boolean result = service.toggle(1L, 10L, 1);

        assertTrue(result);
        ArgumentCaptor<LikeCollect> captor = ArgumentCaptor.forClass(LikeCollect.class);
        verify(likeCollectMapper).insert(captor.capture());
        verify(articleMapper).update(eq(null), any());
    }

    @Test
    void toggle_returnsTrueOnConcurrentInsertConflict_withoutDoubleCount() {
        when(articleMapper.selectById(10L)).thenReturn(new Article());
        when(likeCollectMapper.selectOne(any())).thenReturn(null);
        when(likeCollectMapper.insert(any(LikeCollect.class))).thenThrow(new DataIntegrityViolationException("dup"));

        boolean result = service.toggle(1L, 10L, 1);

        // 并发唯一键冲突：视为已点赞成功，且不重复 +1
        assertTrue(result);
        verify(articleMapper, never()).update(eq(null), any());
    }

    @Test
    void toggle_deletesAndDecrements_whenExisting() {
        LikeCollect existing = new LikeCollect();
        when(articleMapper.selectById(10L)).thenReturn(new Article());
        when(likeCollectMapper.selectOne(any())).thenReturn(existing);

        boolean result = service.toggle(1L, 10L, 1);

        assertFalse(result);
        verify(likeCollectMapper).deleteById(existing);
        verify(articleMapper).update(eq(null), any());
    }

    @Test
    void toggle_rejectsNullArticle() {
        when(articleMapper.selectById(10L)).thenReturn(null);

        assertThrows(BizException.class, () -> service.toggle(1L, 10L, 1));
    }
}
