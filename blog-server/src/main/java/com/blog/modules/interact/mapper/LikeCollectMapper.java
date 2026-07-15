package com.blog.modules.interact.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.modules.interact.entity.LikeCollect;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface LikeCollectMapper extends BaseMapper<LikeCollect> {

    int countByArticleAndType(@Param("articleId") Long articleId, @Param("type") Integer type);

    @Select("<script>" +
            "SELECT article_id AS articleId, COUNT(*) AS cnt FROM blog_like_collect " +
            "WHERE type = #{type} AND article_id IN " +
            "<foreach collection='articleIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> " +
            "GROUP BY article_id" +
            "</script>")
    List<Map<String, Object>> countByArticlesAndType(@Param("articleIds") List<Long> articleIds, @Param("type") int type);
}
