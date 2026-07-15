package com.blog.modules.agent.tool;

import com.blog.modules.article.service.ArticleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 工具：获取站点概览统计（文章数、分类、标签、总浏览量等）。
 *
 * <p>当模型被问到"你有多少篇文章""站点概况"等问题时使用。</p>
 */
@RequiredArgsConstructor
@Component
public class GetSiteStatsTool implements AgentTool {

    private final ArticleService articleService;

    @Override
    public String name() {
        return "get_site_stats";
    }

    @Override
    public String description() {
        return "获取博客站点的整体统计信息，包括文章总数、已发布数、草稿数、分类数、标签数与总浏览量。"
                + "当用户询问站点概况、文章数量等宏观问题时使用。";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", new LinkedHashMap<>());
        schema.put("required", List.of());
        return schema;
    }

    @Override
    public String execute(Map<String, Object> args) {
        Map<String, Object> stats = articleService.overview();
        StringBuilder sb = new StringBuilder("站点概览：\n");
        sb.append("- 文章总数：").append(stats.get("articleCount")).append("\n");
        sb.append("- 已发布：").append(stats.get("published"))
                .append("，草稿：").append(stats.get("draft")).append("\n");
        sb.append("- 分类数：").append(stats.get("categoryCount"))
                .append("，标签数：").append(stats.get("tagCount")).append("\n");
        sb.append("- 总浏览量：").append(stats.get("totalViews"));
        return sb.toString();
    }
}
