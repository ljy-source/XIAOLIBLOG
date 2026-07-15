package com.blog.modules.interact.service;

import java.util.List;
import java.util.Map;

public interface LikeCollectService {

    /**
     * 切换点赞/收藏
     * @return 切换后的状态: true=已点赞/收藏, false=取消
     */
    boolean toggle(Long userId, Long articleId, int type);

    boolean exists(Long userId, Long articleId, int type);

    int countByArticle(Long articleId, int type);

    /**
     * 批量统计多篇文章的点赞/收藏真实记录数。
     * @return key=articleId, value=对应类型的记录数
     */
    Map<Long, Integer> countMap(List<Long> articleIds, int type);

    /**
     * 读取文章点赞/收藏的当前人数（以 blog_like_collect 真实记录为准）。
     */
    int getArticleCount(Long articleId, int type);
}
