package com.blog.modules.article.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.modules.article.entity.Article;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface ArticleMapper extends BaseMapper<Article> {

    /**
     * 归档页：按 年-月 聚合已发布文章计数（服务端 GROUP BY，避免全表统计）。
     * 返回字段：yr(年) / mo(月) / cnt(该月文章数)。
     */
    @Select("SELECT YEAR(COALESCE(publish_time, create_time)) AS yr, " +
            "MONTH(COALESCE(publish_time, create_time)) AS mo, " +
            "COUNT(*) AS cnt " +
            "FROM blog_article WHERE status = 1 AND deleted = 0 " +
            "GROUP BY YEAR(COALESCE(publish_time, create_time)), MONTH(COALESCE(publish_time, create_time)) " +
            "ORDER BY yr DESC, mo DESC")
    List<Map<String, Object>> selectArchiveMonthCounts();
}
