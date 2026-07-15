package com.blog.modules.agent.tool;

import com.blog.common.result.PageResult;
import com.blog.modules.article.dto.ArticleQueryDTO;
import com.blog.modules.article.entity.Article;
import com.blog.modules.article.entity.Tag;
import com.blog.modules.article.mapper.ArticleTagMapper;
import com.blog.modules.article.mapper.TagMapper;
import com.blog.modules.article.service.ArticleService;
import com.blog.modules.article.vo.ArticleVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 工具：按关键词搜索博客文章（已发布）。
 *
 * <p>搜索范围包含标题、摘要<strong>以及标签名</strong>，
 * 让对话助手能通过标签名也能找到对应文章。</p>
 */
@RequiredArgsConstructor
@Component
public class SearchArticlesTool implements AgentTool {

    private final ArticleService articleService;
    private final TagMapper tagMapper;
    private final ArticleTagMapper articleTagMapper;

    @Override
    public String name() {
        return "search_articles";
    }

    @Override
    public String description() {
        return "根据关键词搜索博客已发布文章，支持标题、摘要和标签名匹配，"
                + "返回匹配文章的标题、摘要与链接。"
                + "当用户问到某篇具体文章、某个主题/标签是否写过、想找相关文章时使用。";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        Map<String, Object> keyword = new LinkedHashMap<>();
        keyword.put("type", "string");
        keyword.put("description", "搜索关键词，例如文章主题、技术名词、标签名或标题片段");
        props.put("keyword", keyword);
        schema.put("properties", props);
        schema.put("required", List.of("keyword"));
        return schema;
    }

    @Override
    public String execute(Map<String, Object> args) {
        Object kw = args == null ? null : args.get("keyword");
        String keyword = kw == null ? "" : String.valueOf(kw).trim();
        if (keyword.isBlank()) {
            return "未提供搜索关键词";
        }

        // 1) 标题 + 摘要搜索（原有逻辑）
        ArticleQueryDTO q = new ArticleQueryDTO();
        q.setKeyword(keyword);
        q.setStatus(1);
        q.setPageSize(5);
        q.setOrderBy("view_count_desc");
        PageResult<ArticleVO> pr = articleService.page(q);
        List<ArticleVO> titleResults = pr != null ? pr.getList() : Collections.emptyList();

        // 2) 标签名模糊匹配 → 取关联文章 ID
        Set<Long> tagArticleIds = findArticleIdsByTagName(keyword);

        // 3) 合并去重：标题命中 ∪ 标签命中，保留顺序（标题优先）
        Set<Long> seenIds = titleResults.stream()
                .map(ArticleVO::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<ArticleVO> merged = new ArrayList<>(titleResults);

        if (!tagArticleIds.isEmpty()) {
            for (Long aid : tagArticleIds) {
                if (!seenIds.contains(aid)) {
                    seenIds.add(aid);
                    try {
                        ArticleVO vo = articleService.getDetail(aid, null, false);
                        merged.add(vo);
                    } catch (Exception ignored) {
                        // 文章不存在或已下架，跳过
                    }
                }
                if (merged.size() >= 5) break; // 总数不超过 pageSize
            }
        }

        if (merged.isEmpty()) {
            return "没有找到与「" + keyword + "」相关的已发布文章。";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("找到 ").append(merged.size()).append(" 篇相关文章：\n");
        int i = 1;
        for (ArticleVO a : merged) {
            sb.append(i++).append(". [id=").append(a.getId()).append("] ").append(a.getTitle());
            if (a.getSummary() != null && !a.getSummary().isBlank()) {
                String s = a.getSummary();
                if (s.length() > 60) {
                    s = s.substring(0, 60) + "…";
                }
                sb.append(" — ").append(s);
            }
            sb.append(" 链接：/article/").append(a.getId()).append("\n");
        }
        return sb.toString().trim();
    }

    /**
     * 通过标签名模糊匹配找到关联的文章 ID 集合。
     * 匹配策略（按优先级）：
     * 1) 直接 LIKE 模糊匹配标签名；
     * 2) 若无结果，去掉关键词与标签名中的空格/连字符后再做包含匹配，
     *    解决用户输入 "springboot" 匹配不到标签 "Spring Boot" 的问题。
     */
    private Set<Long> findArticleIdsByTagName(String keyword) {
        Set<Long> result = new LinkedHashSet<>();

        // 策略1：直接 LIKE 模糊匹配
        List<Tag> tags = tagMapper.selectList(new LambdaQueryWrapper<Tag>()
                .like(Tag::getName, keyword));
        if (tags != null) {
            for (Tag t : tags) {
                List<Long> aids = articleTagMapper.selectArticleIdsByTagId(t.getId());
                if (aids != null) result.addAll(aids);
            }
        }

        // 策略2：如果 LIKE 没命中，尝试"去空格归一化"匹配
        // 例：keyword="springboot" → 归一化后能匹配标签名 "Spring Boot"
        if (result.isEmpty()) {
            String normKw = normalizeKeyword(keyword);
            List<Tag> allTags = tagMapper.selectList(null); // 标签量小(个位数)，全量加载可接受
            if (allTags != null) {
                for (Tag t : allTags) {
                    String normName = normalizeKeyword(t.getName());
                    if (normName.contains(normKw)) {
                        List<Long> aids = articleTagMapper.selectArticleIdsByTagId(t.getId());
                        if (aids != null) result.addAll(aids);
                    }
                }
            }
        }
        return result;
    }

    /** 将文本归一化：转小写、去掉空格和常见分隔符，用于模糊匹配。 */
    private static String normalizeKeyword(String s) {
        if (s == null) return "";
        return s.toLowerCase()
                .replaceAll("[\\s\\-_.]", "");
    }
}
