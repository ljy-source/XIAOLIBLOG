package com.blog.modules.agent.tool;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Agent 工具离线单测：校验元数据、入参 Schema，以及不触发网络/数据库的边界分支。
 * 真实网络/数据库调用不在此覆盖（由 registry 兜底异常），避免测试对外部服务产生依赖。
 */
class AgentToolsTest {

    private final WeatherTool weather = new WeatherTool();
    private final WebPageTool web = new WebPageTool();

    // ---- SearchArticlesTool 元数据校验（无需 Spring 上下文） ----

    @SuppressWarnings("unchecked")
    @Test
    void searchArticlesTool_meta() {
        SearchArticlesTool tool = new SearchArticlesTool(null, null, null);
        assertEquals("search_articles", tool.name());
        assertTrue(tool.description().contains("标签名"), "description 应提到标签名匹配");
        Map<String, Object> p = tool.parameters();
        assertEquals("object", p.get("type"));
        Map<String, Object> props = (Map<String, Object>) p.get("properties");
        assertTrue(props.containsKey("keyword"));
        assertEquals(List.of("keyword"), p.get("required"));
    }

    @Test
    void searchArticlesTool_blankKeyword() {
        SearchArticlesTool tool = new SearchArticlesTool(null, null, null);
        String r = tool.execute(Map.of());
        assertTrue(r.contains("未提供搜索关键词"), "实际：" + r);
        r = tool.execute(Map.of("keyword", "   "));
        assertTrue(r.contains("未提供搜索关键词"), "实际：" + r);
    }

    // ---- WeatherTool ----

    @SuppressWarnings("unchecked")
    @Test
    void weatherTool_meta() {
        assertEquals("get_weather", weather.name());
        assertFalse(weather.description().isBlank());
        Map<String, Object> p = weather.parameters();
        assertEquals("object", p.get("type"));
        Map<String, Object> props = (Map<String, Object>) p.get("properties");
        assertTrue(props.containsKey("city"));
        assertEquals(List.of("city"), p.get("required"));
    }

    @Test
    void weatherTool_blankCity_noNetwork() {
        // 未给城市：直接返回提示，不触发网络
        String r = weather.execute(Map.of());
        assertTrue(r.contains("未提供城市名称"), "实际：" + r);
    }

    @SuppressWarnings("unchecked")
    @Test
    void webTool_meta() {
        assertEquals("web_fetch", web.name());
        assertFalse(web.description().isBlank());
        Map<String, Object> p = web.parameters();
        Map<String, Object> props = (Map<String, Object>) p.get("properties");
        assertTrue(props.containsKey("url"));
        assertTrue(props.containsKey("max_chars"));
        assertEquals(List.of("url"), p.get("required"));
    }

    @Test
    void webTool_rejectsNonHttp_noNetwork() {
        String r = web.execute(Map.of("url", "ftp://example.com/x"));
        assertTrue(r.contains("仅支持 http/https"), "实际：" + r);
    }

    @Test
    void webTool_rejectsPrivateHost_noNetwork() {
        // localhost 解析为环回地址，应被 SSRF 防护拦截，且无需真实网络
        String r = web.execute(Map.of("url", "http://localhost:8080/secret"));
        assertTrue(r.contains("安全限制"), "应为安全限制提示，实际：" + r);
    }
}
