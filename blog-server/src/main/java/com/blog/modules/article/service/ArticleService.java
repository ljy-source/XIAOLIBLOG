package com.blog.modules.article.service;

import com.blog.common.result.PageResult;
import com.blog.modules.article.dto.ArticleQueryDTO;
import com.blog.modules.article.dto.ArticleSaveDTO;
import com.blog.modules.article.vo.ArchiveVO;
import com.blog.modules.article.vo.ArticleDetailVO;
import com.blog.modules.article.vo.ArticleVO;

import java.util.List;
import java.util.Map;

public interface ArticleService {

    ArticleDetailVO getDetail(Long id, Long currentUserId, boolean increaseView);

    PageResult<ArticleVO> page(ArticleQueryDTO q);

    List<ArticleVO> listHot(int limit);

    List<ArticleVO> listLatest(int limit);

    List<ArticleVO> listFeatured(int limit);

    /** 相关推荐（标签共现） */
    List<ArticleVO> listRelated(Long articleId, int limit);

    /** 个性化推荐：登录用户按互动标签偏好，否则返回热门 */
    List<ArticleVO> listRecommend(Long userId, int limit);

    Long create(ArticleSaveDTO dto, Long userId);

    void update(Long id, ArticleSaveDTO dto, Long userId);

    void delete(Long id, Long userId);

    void updateStatus(Long id, Integer status, Long userId);

    void updateTopFeatured(Long id, Integer isTop, Integer isFeatured, Long userId);

    List<ArchiveVO> archives();

    /** 站点地图/排行 */
    Map<String, Object> overview();

    /** 增加阅读量 (Redis 计数, 定时落库) */
    void increaseView(Long id);
}
