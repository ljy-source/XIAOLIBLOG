package com.blog.modules.agent.tool;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 工具：抓取指定网页并提取可读正文（免 API Key，基于 JDK {@link HttpClient}）。
 *
 * <p>自动去除 HTML 标签 / 脚本 / 样式，返回纯文本片段供模型引用。依赖出站网络；
 * 失败/离线时返回友好错误文本。带基础 SSRF 防护：拒绝 http/https 以外的协议，
 * 以及解析为内网/环回/链路本地地址的主机。</p>
 *
 * <p>受 {@code blog.agent.tools.web.enabled} 配置门控（默认开启）。</p>
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "blog.agent.tools.web", name = "enabled", havingValue = "true", matchIfMissing = true)
public class WebPageTool implements AgentTool {

    private static final int DEFAULT_MAX = 2000;
    private static final int HARD_MAX = 8000;
    private static final int MAX_REDIRECTS = 5;
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            // 关闭自动重定向：由下方逻辑手动跟随，并在每次跳转后重新做 SSRF 校验
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    @Override
    public String name() {
        return "web_fetch";
    }

    @Override
    public String description() {
        return "抓取并提取指定网页的可读正文文本（自动去除 HTML 标签、脚本、样式）。"
                + "当用户给出具体网址、想了解某个网页内容、或需要引用外部文章/文档时使用。"
                + "仅接受 http/https 链接，返回截取后的纯文本片段（过长会截断）。";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        Map<String, Object> url = new LinkedHashMap<>();
        url.put("type", "string");
        url.put("description", "要抓取的网页 URL，必须以 http:// 或 https:// 开头");
        props.put("url", url);
        Map<String, Object> max = new LinkedHashMap<>();
        max.put("type", "integer");
        max.put("description", "返回的最大字符数（默认 2000，最大 8000）");
        props.put("max_chars", max);
        schema.put("properties", props);
        schema.put("required", List.of("url"));
        return schema;
    }

    @Override
    public String execute(Map<String, Object> args) {
        Object u = args == null ? null : args.get("url");
        String url = u == null ? "" : String.valueOf(u).trim();
        if (url.isBlank()) {
            return "未提供网页 URL";
        }
        int max = DEFAULT_MAX;
        Object m = args.get("max_chars");
        if (m != null) {
            try {
                max = Integer.parseInt(String.valueOf(m).trim());
            } catch (Exception ignored) {
                // 解析失败时回落默认值
            }
        }
        max = Math.max(200, Math.min(HARD_MAX, max));

        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return "仅支持 http/https 链接";
        }
        // 手动跟随重定向：每一跳都重新做 SSRF 校验，防止通过 302 跳转到内网/元数据地址（DNS 重绑定）
        try {
            String current = url;
            for (int i = 0; i <= MAX_REDIRECTS; i++) {
                URI uri = URI.create(current);
                String host = uri.getHost();
                if (host == null || host.isBlank()) {
                    return "URL 主机无效";
                }
                if (isPrivateHost(host)) {
                    return "出于安全限制，无法抓取内网/本地地址";
                }
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(uri)
                        .timeout(Duration.ofSeconds(12))
                        .header("User-Agent", "Mozilla/5.0 (BlogAgent/1.0)")
                        .GET()
                        .build();
                HttpResponse<String> r = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (r.statusCode() >= 300 && r.statusCode() < 400 && i < MAX_REDIRECTS) {
                    String loc = r.headers().firstValue("Location").orElse(null);
                    if (loc == null || loc.isBlank()) break;
                    current = uri.resolve(loc).toString();
                    continue;
                }
                if (r.statusCode() != 200) {
                    return "抓取失败：HTTP " + r.statusCode();
                }
                String text = toText(r.body());
                if (text.isBlank()) {
                    return "（页面未提取到可读文本，可能是纯脚本/图片页面）";
                }
                if (text.length() > max) {
                    text = text.substring(0, max) + "\n…[已截断，原文较长]";
                }
                return "网页内容（来自 " + host + "）：\n" + text;
            }
            return "抓取失败：重定向次数过多或目标不可达";
        } catch (Exception e) {
            log.warn("网页抓取失败: {}", e.getMessage());
            return "网页抓取失败：" + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }

    /** 基础 SSRF 防护：拒绝环回/链路本地/站点本地地址。 */
    private boolean isPrivateHost(String host) {
        String h = host.toLowerCase();
        if (h.equals("localhost") || h.endsWith(".localhost") || h.endsWith(".internal")) {
            return true;
        }
        String ip = h.startsWith("[") ? h.substring(1, h.indexOf("]")) : h;
        try {
            InetAddress addr = InetAddress.getByName(ip);
            return addr.isLoopbackAddress() || addr.isLinkLocalAddress() || addr.isSiteLocalAddress();
        } catch (Exception e) {
            // 解析失败时的字符串兜底
            return h.contains("127.0.0.1") || h.contains("0.0.0.0")
                    || h.startsWith("10.") || h.startsWith("192.168.") || h.startsWith("169.254.");
        }
    }

    /** 极简 HTML→纯文本：去块级标签、去脚本样式、解实体、压空白。 */
    private static String toText(String html) {
        if (html == null) {
            return "";
        }
        String s = html;
        s = Pattern.compile("(?is)<(script|style|noscript|head|svg|template)[\\s\\S]*?</\\1>")
                .matcher(s).replaceAll(" ");
        s = Pattern.compile("(?is)<!--[\\s\\S]*?-->").matcher(s).replaceAll(" ");
        s = Pattern.compile("(?i)<(br|/p|/div|/li|/h[1-6]|/tr|/section|/article)[\\s\\r\\n]*>")
                .matcher(s).replaceAll("\n");
        s = Pattern.compile("(?is)<[^>]+>").matcher(s).replaceAll(" ");
        s = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
                .replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
                .replace("&apos;", "'");
        s = Pattern.compile("[ \\t　]+").matcher(s).replaceAll(" ");
        s = Pattern.compile("\\n{3,}").matcher(s).replaceAll("\n\n").trim();
        return s;
    }
}
