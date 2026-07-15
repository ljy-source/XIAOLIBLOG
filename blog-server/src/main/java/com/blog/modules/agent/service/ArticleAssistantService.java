package com.blog.modules.agent.service;

import java.util.List;

/**
 * AI 写作辅助服务：面向文章编辑场景的一次性能力（无需工具循环）。
 */
public interface ArticleAssistantService {

    /** 生成文章摘要。 */
    String summary(String title, String content);

    /** 建议标签（topN 个）。 */
    List<String> tags(String title, String content, int topN);

    /** 全文润色（返回 Markdown）。 */
    String polish(String title, String content);

    /** 翻译正文到目标语言（返回 Markdown）。 */
    String translate(String content, String targetLang);
}
