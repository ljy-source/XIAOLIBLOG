package com.blog.modules.agent.tool;

import com.blog.modules.article.service.ArticleService;
import com.blog.modules.article.vo.ArticleDetailVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 工具：获取单篇文章的详情（标题、摘要、正文片段）。
 *
 * <p>当模型需要"读"某篇文章的具体内容来回答时使用。</p>
 */
@RequiredArgsConstructor
@Component
public class GetArticleTool implements AgentTool {

    private final ArticleService articleService;

    @Override
    public String name() {
        return "get_article";
    }

    @Override
    public String description() {
        return "获取指定文章的详细内容（标题、摘要与正文片段），用于深入回答关于某篇文章的问题。";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        Map<String, Object> id = new LinkedHashMap<>();
        id.put("type", "integer");
        id.put("description", "文章 ID");
        props.put("id", id);
        schema.put("properties", props);
        schema.put("required", List.of("id"));
        return schema;
    }

    @Override
    public String execute(Map<String, Object> args) {
        Object idObj = args == null ? null : args.get("id");
        if (idObj == null) {
            return "未提供文章 ID";
        }
        Long id;
        try {
            id = Long.valueOf(String.valueOf(idObj));
        } catch (NumberFormatException e) {
            return "文章 ID 格式不正确: " + idObj;
        }
        ArticleDetailVO detail;
        try {
            detail = articleService.getDetail(id, null, false);
        } catch (Exception e) {
            return "获取文章失败: " + e.getMessage();
        }
        if (detail == null) {
            return "未找到 ID 为 " + id + " 的文章";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("标题：").append(detail.getTitle()).append("\n");
        if (detail.getSummary() != null && !detail.getSummary().isBlank()) {
            sb.append("摘要：").append(detail.getSummary()).append("\n");
        }
        String plain = stripMarkdown(detail.getContent());
        if (plain.length() > 600) {
            plain = plain.substring(0, 600) + "…（正文较长，已截断）";
        }
        sb.append("正文片段：\n").append(plain).append("\n");
        sb.append("链接：/article/").append(id);
        return sb.toString();
    }

    /** 简易去除 Markdown 标记，得到近似纯文本。 */
    private String stripMarkdown(String md) {
        if (md == null) {
            return "";
        }
        String s = md;
        s = s.replaceAll("(?s)```.*?```", " ");
        s = s.replaceAll("`[^`]*`", " ");
        s = s.replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", " ");
        s = s.replaceAll("\\[([^\\]]*)\\]\\([^)]*\\)", "$1");
        s = s.replaceAll("(?m)^\\s{0,3}#{1,6}\\s*", "");
        s = s.replaceAll("[*_>#~\\-]+", " ");
        s = s.replaceAll("\\s+", " ");
        return s.trim();
    }
}
