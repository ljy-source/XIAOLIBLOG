package com.blog.modules.agent.service.impl;

import com.blog.modules.agent.config.AgentProperties;
import com.blog.modules.agent.service.AgentService;
import com.blog.modules.agent.service.AgentStatsService;
import com.blog.modules.agent.tool.AgentTool;
import com.blog.modules.agent.tool.AgentToolRegistry;
import com.blog.modules.site.service.SiteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证 ChatServiceImpl 的 mock 规则对话：问候 / 统计 / 检索 / 时间 四条分支都能正确调用工具。
 * mockAnswer 为私有方法，这里通过反射调用以做确定性断言。
 */
@ExtendWith(MockitoExtension.class)
class ChatServiceImplMockTest {

    @Mock
    private AgentProperties props;
    @Mock
    private AgentService agentService;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private AgentStatsService agentStats;
    @Mock
    private SiteService siteService;

    private ChatServiceImpl service;

    @BeforeEach
    void setUp() {
        AgentTool statsTool = new AgentTool() {
            public String name() { return "get_site_stats"; }
            public String description() { return "站点统计"; }
            public Map<String, Object> parameters() {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("type", "object");
                m.put("properties", new LinkedHashMap<>());
                m.put("required", List.of());
                return m;
            }
            public String execute(Map<String, Object> args) { return "文章总数：10，已发布：8"; }
        };
        AgentTool searchTool = new AgentTool() {
            public String name() { return "search_articles"; }
            public String description() { return "搜索文章"; }
            public Map<String, Object> parameters() {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("type", "object");
                m.put("properties", new LinkedHashMap<>());
                m.put("required", List.of());
                return m;
            }
            public String execute(Map<String, Object> args) {
                return "找到 1 篇相关文章：\n1. [id=1] Spring Security 入门 — 摘要 链接：/article/1";
            }
        };
        AgentTool timeTool = new AgentTool() {
            public String name() { return "get_current_time"; }
            public String description() { return "当前时间"; }
            public Map<String, Object> parameters() { return Map.of(); }
            public String execute(Map<String, Object> args) {
                return "当前时间：2026-07-13 21:00:00（星期一，2026年7月13日）";
            }
        };
        AgentToolRegistry registry = new AgentToolRegistry(List.of(statsTool, searchTool, timeTool));
        service = new ChatServiceImpl(props, agentService, registry, agentStats, redisTemplate, siteService);
    }

    private String invokeMockAnswer(String msg) throws Exception {
        Method m = ChatServiceImpl.class.getDeclaredMethod("mockAnswer", String.class);
        m.setAccessible(true);
        return (String) m.invoke(service, msg);
    }

    @Test
    void greeting_returnsAssistantIntro() throws Exception {
        String r = invokeMockAnswer("你好呀");
        assertTrue(r.contains("AI 助手"), "问候应返回助手介绍");
    }

    @Test
    void statsQuestion_callsSiteStatsTool() throws Exception {
        String r = invokeMockAnswer("你有多少篇文章");
        assertTrue(r.contains("（本地演示模式"), "统计分支应带演示标记");
        assertTrue(r.contains("文章总数：10"), "应调用 get_site_stats 工具");
    }

    @Test
    void articleQuestion_callsSearchTool() throws Exception {
        String r = invokeMockAnswer("讲 Spring Security 的那篇讲了啥");
        assertTrue(r.contains("相关文章"), "检索分支应展示相关文章");
        assertTrue(r.contains("/article/1"), "应带文章链接");
    }

    @Test
    void timeQuestion_callsCurrentTimeTool() throws Exception {
        String r = invokeMockAnswer("今天几号了");
        assertTrue(r.contains("（本地演示模式"), "时间分支应带演示标记");
        assertTrue(r.contains("2026-07-13 21:00:00"), "应调用 get_current_time 工具");
    }
}
