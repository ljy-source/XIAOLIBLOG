package com.blog.modules.agent.service.impl;

import com.blog.common.exception.BizException;
import com.blog.modules.agent.client.AgentClient;
import com.blog.modules.agent.client.ChatMessage;
import com.blog.modules.agent.config.AgentProperties;
import com.blog.modules.agent.service.AgentStatsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

/**
 * 写作辅助服务单元测试：覆盖 mock 规则路径、真实路径的 prompt 构造与解析、以及未启用时的护栏。
 */
@ExtendWith(MockitoExtension.class)
class ArticleAssistantServiceImplTest {

    @Mock
    private AgentClient agentClient;
    @Mock
    private AgentStatsService agentStats;

    // AgentProperties 是简单 POJO，直接 new 真实对象注入，便于切换开关
    private final AgentProperties props = new AgentProperties();

    private ArticleAssistantServiceImpl service;

    @BeforeEach
    void setUp() {
        // 手动构造以注入真实 props（便于逐用例切换 enabled/mock/apiKey）
        service = new ArticleAssistantServiceImpl(props, agentClient, agentStats);
    }

    // ---------- 护栏 ----------

    @Test
    void disabled_throws503() {
        props.setEnabled(false);
        BizException ex = assertThrows(BizException.class,
                () -> service.summary("t", "内容"));
        assertEquals(503, ex.getCode());
        verifyNoInteractions(agentClient);
    }

    @Test
    void enabledButNoKeyAndNotMock_throws503() {
        props.setEnabled(true);
        props.setMock(false);
        props.setApiKey("");
        BizException ex = assertThrows(BizException.class,
                () -> service.summary("t", "内容"));
        assertEquals(503, ex.getCode());
        verifyNoInteractions(agentClient);
    }

    // ---------- mock 路径（确定性，可精确断言） ----------

    @Test
    void mockSummary_stripsMarkdownAndNotBlank() {
        props.setEnabled(true);
        props.setMock(true);
        String md = "# 标题\n\n这是一篇讲 Spring Boot 的文章，介绍了核心用法与实践经验。";
        String summary = service.summary("标题", md);
        assertFalse(summary.contains("#"), "摘要不应保留 Markdown 标题符号");
        assertFalse(summary.isBlank());
        // mock 模式不应调用真实客户端
        verifyNoInteractions(agentClient);
    }

    @Test
    void mockTags_hitsTechDictionary() {
        props.setEnabled(true);
        props.setMock(true);
        List<String> tags = service.tags("Spring Boot 与 Redis 实战",
                "本文讲解 Spring Boot 整合 Redis 做缓存，也提到 MySQL 与安全。Redis 很重要，Redis 再次出现。", 5);
        assertTrue(tags.contains("Spring Boot"), "应命中词典标签 Spring Boot");
        assertTrue(tags.contains("Redis"), "应命中词典标签 Redis");
        assertTrue(tags.size() <= 5);
        verifyNoInteractions(agentClient);
    }

    @Test
    void mockPolish_returnsPlaceholderWithOriginal() {
        props.setEnabled(true);
        props.setMock(true);
        String out = service.polish("t", "原始正文");
        assertTrue(out.contains("原始正文"));
        assertTrue(out.contains("本地演示模式"));
        verifyNoInteractions(agentClient);
    }

    @Test
    void mockTranslate_includesTargetLang() {
        props.setEnabled(true);
        props.setMock(true);
        String out = service.translate("hello", "ja");
        assertTrue(out.contains("ja"));
        assertTrue(out.contains("hello"));
        verifyNoInteractions(agentClient);
    }

    // ---------- 真实路径（mock AgentClient） ----------

    @Test
    void realSummary_callsClientWithSystemAndUser() {
        props.setEnabled(true);
        props.setMock(false);
        props.setApiKey("sk-test");
        when(agentClient.chat(anyList())).thenReturn("这是摘要");

        String summary = service.summary("标题X", "正文内容");

        assertEquals("这是摘要", summary);
        ArgumentCaptor<List<ChatMessage>> captor = ArgumentCaptor.forClass(List.class);
        verify(agentClient).chat(captor.capture());
        List<ChatMessage> msgs = captor.getValue();
        assertEquals(2, msgs.size());
        assertEquals("system", msgs.get(0).getRole());
        assertEquals("user", msgs.get(1).getRole());
        assertTrue(msgs.get(1).getContent().contains("标题X"));
        assertTrue(msgs.get(1).getContent().contains("正文内容"));
    }

    @Test
    void realTags_parsesCommaSeparatedAndLimits() {
        props.setEnabled(true);
        props.setMock(false);
        props.setApiKey("sk-test");
        // 模型返回带编号/多分隔符/重复，验证清洗与去重与截断
        when(agentClient.chat(anyList())).thenReturn("1. Java，Spring、Redis, Redis\nMySQL");

        List<String> tags = service.tags("t", "c", 3);

        assertEquals(3, tags.size());
        assertEquals(List.of("Java", "Spring", "Redis"), tags);
    }
}
