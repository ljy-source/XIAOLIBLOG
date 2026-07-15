package com.blog.common.util;

import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;

import java.util.List;

/**
 * Markdown / HTML 工具
 */
public final class MarkdownUtil {

    private static final Parser PARSER = Parser.builder()
            .extensions(List.of(TablesExtension.create()))
            .build();
    private static final HtmlRenderer RENDERER = HtmlRenderer.builder()
            .extensions(List.of(TablesExtension.create()))
            .build();

    /** 文章正文: 允许更多富文本标签 */
    private static final Safelist ARTICLE_SAFE = Safelist.relaxed()
            .addTags("pre", "code", "img", "h1", "h2", "h3", "h4", "h5", "h6", "hr", "br", "table", "thead", "tbody", "tr", "th", "td", "del", "sup", "sub")
            .addAttributes("code", "class")
            .addAttributes("pre", "class")
            .addAttributes("img", "src", "alt", "title", "width", "height")
            .addAttributes("a", "href", "title", "target", "rel")
            .addAttributes("th", "align")
            .addAttributes("td", "align")
            .addProtocols("img", "src", "http", "https", "data")
            .addProtocols("a", "href", "http", "https", "mailto");

    /** 评论: 仅允许简单标签 */
    private static final Safelist COMMENT_SAFE = Safelist.basic()
            .addTags("br");

    private MarkdownUtil() {}

    public static String renderHtml(String markdown) {
        if (markdown == null) return "";
        String html = RENDERER.render(PARSER.parse(markdown));
        return sanitizeArticle(html);
    }

    public static String sanitizeArticle(String html) {
        if (html == null) return "";
        Document doc = Jsoup.parseBodyFragment(html);
        // 给所有 a 标签添加 target=_blank rel=noopener
        doc.select("a[href]").forEach(a -> {
            String href = a.attr("href");
            if (href.startsWith("http")) {
                a.attr("target", "_blank");
                a.attr("rel", "noopener noreferrer");
            }
        });
        // 移除 on* 事件
        doc.select("*").forEach(MarkdownUtil::stripOnAttributes);
        return Jsoup.clean(doc.body().html(), ARTICLE_SAFE);
    }

    public static String sanitizeComment(String content) {
        if (content == null) return "";
        return Jsoup.clean(content, COMMENT_SAFE);
    }

    private static void stripOnAttributes(Element el) {
        el.attributes().forEach(attr -> {
            if (attr.getKey().toLowerCase().startsWith("on")) {
                el.removeAttr(attr.getKey());
            }
            String val = attr.getValue();
            if (val != null) {
                String lower = val.toLowerCase().trim();
                if (lower.startsWith("javascript:") || lower.startsWith("vbscript:")) {
                    el.removeAttr(attr.getKey());
                }
            }
        });
    }
}
