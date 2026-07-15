package com.blog.modules.interact.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.blog.common.exception.BizException;
import com.blog.modules.article.entity.Article;
import org.springframework.dao.DataIntegrityViolationException;
import com.blog.modules.article.mapper.ArticleMapper;
import com.blog.modules.interact.entity.LikeCollect;
import com.blog.modules.interact.mapper.LikeCollectMapper;
import com.blog.modules.interact.service.LikeCollectService;
import com.blog.modules.notification.service.NotificationService;
import com.blog.modules.user.entity.User;
import com.blog.modules.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LikeCollectServiceImpl implements LikeCollectService {

    private final LikeCollectMapper likeCollectMapper;
    private final ArticleMapper articleMapper;
    private final NotificationService notificationService;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public boolean toggle(Long userId, Long articleId, int type) {
        if (articleId == null) throw BizException.badRequest("articleId 不能为空");
        Article a = articleMapper.selectById(articleId);
        if (a == null) throw BizException.notFound("文章不存在");

        LikeCollect existing = likeCollectMapper.selectOne(new LambdaQueryWrapper<LikeCollect>()
                .eq(LikeCollect::getUserId, userId)
                .eq(LikeCollect::getArticleId, articleId)
                .eq(LikeCollect::getType, type));
        if (existing != null) {
            likeCollectMapper.deleteById(existing);
            // 计数 -1
            String col = type == 1 ? "like_count" : "collect_count";
            articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                    .eq(Article::getId, articleId)
                    .setSql(col + " = IF(" + col + " > 0, " + col + " - 1, 0)"));
            // 取消点赞文章 → 通知作者（收藏不通知）
            if (type == 1) {
                try {
                    Article art = articleMapper.selectById(articleId);
                    if (art != null && art.getUserId() != null && !art.getUserId().equals(userId)) {
                        User u = userMapper.selectById(userId);
                        String name = u != null ? (u.getNickname() != null ? u.getNickname() : u.getUsername()) : "有人";
                        String title = art.getTitle() != null
                                ? (art.getTitle().length() > 20 ? art.getTitle().substring(0, 20) + "…" : art.getTitle())
                                : "";
                        notificationService.notify(art.getUserId(),
                                com.blog.common.constant.CommonConstants.NotifyType.ARTICLE_UNLIKE,
                                "有人取消了点赞",
                                name + " 取消了《" + title + "》的点赞",
                                articleId, userId);
                    }
                } catch (Exception e) {
                    log.warn("取消点赞通知发送失败(已忽略): {}", e.getMessage());
                }
            }
            return false;
        } else {
            LikeCollect lc = new LikeCollect();
            lc.setUserId(userId);
            lc.setArticleId(articleId);
            lc.setType(type);
            try {
                likeCollectMapper.insert(lc);
            } catch (DataIntegrityViolationException e) {
                // 并发竞态：另一条请求已插入同 (user, article, type) 记录（唯一键冲突）。
                // 视为已点赞/收藏成功——计数已由对方 +1，本方不再重复 +1，避免抛 500 与重复计数。
                return true;
            }
            String col = type == 1 ? "like_count" : "collect_count";
            articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                    .eq(Article::getId, articleId)
                    .setSql(col + " = " + col + " + 1"));
            // 点赞文章 → 通知作者（收藏不通知，避免打扰）
            if (type == 1) {
                try {
                    Article art = articleMapper.selectById(articleId);
                    if (art != null && art.getUserId() != null && !art.getUserId().equals(userId)) {
                        User u = userMapper.selectById(userId);
                        String name = u != null ? (u.getNickname() != null ? u.getNickname() : u.getUsername()) : "有人";
                        String title = art.getTitle() != null
                                ? (art.getTitle().length() > 20 ? art.getTitle().substring(0, 20) + "…" : art.getTitle())
                                : "";
                        notificationService.notify(art.getUserId(),
                                com.blog.common.constant.CommonConstants.NotifyType.ARTICLE_LIKE,
                                "有人赞了你的文章",
                                name + " 赞了《" + title + "》",
                                articleId, userId);
                    }
                } catch (Exception e) {
                    log.warn("点赞通知发送失败(已忽略): {}", e.getMessage());
                }
            }
            return true;
        }
    }

    @Override
    public boolean exists(Long userId, Long articleId, int type) {
        return likeCollectMapper.selectCount(new LambdaQueryWrapper<LikeCollect>()
                .eq(LikeCollect::getUserId, userId)
                .eq(LikeCollect::getArticleId, articleId)
                .eq(LikeCollect::getType, type)) > 0;
    }

    @Override
    public int countByArticle(Long articleId, int type) {
        return likeCollectMapper.countByArticleAndType(articleId, type);
    }

    @Override
    public Map<Long, Integer> countMap(List<Long> articleIds, int type) {
        if (articleIds == null || articleIds.isEmpty()) return Collections.emptyMap();
        List<Map<String, Object>> rows = likeCollectMapper.countByArticlesAndType(articleIds, type);
        Map<Long, Integer> map = new HashMap<>(rows.size());
        for (Map<String, Object> r : rows) {
            Long aid = ((Number) r.get("articleId")).longValue();
            Integer cnt = ((Number) r.get("cnt")).intValue();
            map.put(aid, cnt);
        }
        return map;
    }

    @Override
    public int getArticleCount(Long articleId, int type) {
        // 以 blog_like_collect 真实记录为准，避免与文章表冗余字段不同步
        return countByArticle(articleId, type);
    }
}
