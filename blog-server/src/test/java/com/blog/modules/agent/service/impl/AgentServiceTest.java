package com.blog.modules.agent.service.impl;

import com.blog.common.exception.BizException;
import com.blog.modules.agent.client.AgentClient;
import com.blog.modules.agent.client.ChatCompletionResult;
import com.blog.modules.agent.client.ChatMessage;
import com.blog.modules.agent.client.ToolCall;
import com.blog.modules.agent.config.AgentProperties;
import com.blog.modules.agent.tool.AgentTool;
import com.blog.modules.agent.tool.AgentToolRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 验证 AgentService 的 ReAct 循环：模型请求工具 → 执行 → 回传 → 收敛。
 */
@ExtendWith(MockitoExtension.class)
class AgentServiceTest {

    @Mock
    private AgentClient agentClient;
    @Mock
    private AgentProperties props;

    private AgentToolRegistry registry;
    private AgentServiceImpl service;

    @BeforeEach
    void setUp() {
        AgentTool fakeTool = new AgentTool() {
            public String name() { return "get_weather"; }
            public String description() { return "查询天气"; }
            public Map<String, Object> parameters() {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("type", "object");
                m.put("properties", new LinkedHashMap<>());
                m.put("required", List.of());
                return m;
            }
            public String execute(Map<String, Object> args) { return "晴 25℃"; }
        };
        registry = new AgentToolRegistry(List.of(fakeTool));
        service = new AgentServiceImpl(props, agentClient, registry);
    }

    @Test
    void reactLoop_convergesAfterToolCall() {
        when(props.isRealReady()).thenReturn(true);
        when(props.getMaxIterations()).thenReturn(5);

        ToolCall call = new ToolCall("call_1", "get_weather", "{}");
        when(agentClient.complete(anyList(), anyList()))
                .thenReturn(new ChatCompletionResult(null, List.of(call), "tool_calls"))
                .thenReturn(new ChatCompletionResult("今天天气晴，25度。", List.of(), "stop"));

        String answer = service.run(List.of(ChatMessage.user("天气怎么样？")));

        assertEquals("今天天气晴，25度。", answer);
        // 一次工具调用 → 两次 complete（首轮请求工具 + 次轮出终态）
        verify(agentClient, times(2)).complete(anyList(), anyList());
    }

    @Test
    void exceedsMaxIterations_throws() {
        when(props.isRealReady()).thenReturn(true);
        when(props.getMaxIterations()).thenReturn(2);

        ToolCall call = new ToolCall("c", "get_weather", "{}");
        when(agentClient.complete(anyList(), anyList()))
                .thenReturn(new ChatCompletionResult(null, List.of(call), "tool_calls"));

        assertThrows(BizException.class, () -> service.run(List.of(ChatMessage.user("x"))));
    }

    @Test
    void notReady_throws() {
        when(props.isRealReady()).thenReturn(false);
        assertThrows(BizException.class, () -> service.run(List.of(ChatMessage.user("x"))));
    }
}
