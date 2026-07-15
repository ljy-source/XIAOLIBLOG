package com.blog.modules.site.controller;

import cn.hutool.core.util.StrUtil;
import com.blog.common.constant.CommonConstants;
import com.blog.modules.article.entity.Article;
import com.blog.modules.article.mapper.ArticleMapper;
import com.blog.modules.site.service.SiteService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 订阅与 SEO 端点（公开）：RSS 2.0、Sitemap。
 * 站点公开基址取自站点配置 site.baseUrl，缺省回退到本地开发地址。
 */
@RestController
@RequestMapping("/api/v1/feed")
@RequiredArgsConstructor
public class FeedController {

    private final ArticleMapper articleMapper;
    private final SiteService siteService;

    private static final int MAX_ITEMS = 50;
    private static final DateTimeFormatter RSS_DATE = DateTimeFormatter.RFC_1123_DATE_TIME;
    private static final DateTimeFormatter SITEMAP_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private String baseUrl() {
        Map<String, String> cfg = siteService.getConfigMap();
        String url = cfg.get("site.baseUrl");
        if (StrUtil.isBlank(url)) url = "http://localhost:5174";
        return url.replaceAll("/+$", "");
    }

    @GetMapping(value = "/rss", produces = MediaType.APPLICATION_XML_VALUE)
    public String rss() {
        String base = baseUrl();
        List<Article> articles = articleMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, CommonConstants.ArticleStatus.PUBLISHED)
                        .orderByDesc(Article::getPublishTime)
                        .last("LIMIT " + MAX_ITEMS));

        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<rss version=\"2.0\">\n<channel>\n");
        sb.append("<title>小李日记</title>\n");
        sb.append("<link>").append(base).append("</link>\n");
        sb.append("<description>一处安静的写作角落</description>\n");
        sb.append("<language>zh-CN</language>\n");
        for (Article a : articles) {
            String link = base + "/article/" + a.getId();
            sb.append("<item>\n");
            sb.append("<title>").append(escape(a.getTitle())).append("</title>\n");
            sb.append("<link>").append(link).append("</link>\n");
            sb.append("<guid>").append(link).append("</guid>\n");
            if (a.getPublishTime() != null) {
                sb.append("<pubDate>").append(a.getPublishTime().atZone(ZoneId.systemDefault()).format(RSS_DATE)).append("</pubDate>\n");
            }
            String desc = StrUtil.isNotBlank(a.getSummary())
                    ? a.getSummary()
                    : plainText(a.getContent());
            sb.append("<description>").append(escape(desc)).append("</description>\n");
            sb.append("</item>\n");
        }
        sb.append("</channel>\n</rss>");
        return sb.toString();
    }

    @GetMapping(value = "/sitemap", produces = MediaType.APPLICATION_XML_VALUE)
    public String sitemap() {
        String base = baseUrl();
        List<Article> articles = articleMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, CommonConstants.ArticleStatus.PUBLISHED)
                        .orderByDesc(Article::getPublishTime)
                        .last("LIMIT " + MAX_ITEMS));

        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");

        // 静态页
        String[] staticPages = { "", "/category/all", "/tag/all", "/archive", "/about" };
        for (String p : staticPages) {
            sb.append("<url><loc>").append(base).append(p).append("</loc>")
              .append("<changefreq>weekly</changefreq></url>\n");
        }
        // 文章页
        for (Article a : articles) {
            sb.append("<url><loc>").append(base).append("/article/").append(a.getId()).append("</loc>");
            if (a.getPublishTime() != null) {
                sb.append("<lastmod>").append(a.getPublishTime().format(SITEMAP_DATE)).append("</lastmod>");
            }
            sb.append("<changefreq>monthly</changefreq></url>\n");
        }
        sb.append("</urlset>");
        return sb.toString();
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private String plainText(String html) {
        if (html == null) return "";
        return StrUtil.sub(html.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim(), 0, 200);
    }
}
