package com.blog.modules.agent.service.impl;

import com.alibaba.fastjson2.JSON;
import com.blog.common.exception.BizException;
import com.blog.modules.agent.client.AgentClient;
import com.blog.modules.agent.client.ChatCompletionResult;
import com.blog.modules.agent.client.ChatMessage;
import com.blog.modules.agent.client.ToolCall;
import com.blog.modules.agent.config.AgentProperties;
import com.blog.modules.agent.service.AgentService;
import com.blog.modules.agent.tool.AgentToolRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * ReAct 编排实现：在「模型补全」与「工具执行」之间循环，直到模型不再请求工具。
 *
 * <pre>
 * loop (最多 max-iterations 轮):
 *   1. AgentClient.complete(messages + tools)
 *   2. 若含 tool_calls：逐个执行并把结果作为 tool 消息回传，继续循环
 *   3. 否则：返回最终 content
 * </pre>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentServiceImpl implements AgentService {

    private final AgentProperties props;
    private final AgentClient agentClient;
    private final AgentToolRegistry registry;

    @Override
    public String run(List<ChatMessage> messages) {
        if (!props.isRealReady()) {
            throw new BizException(500, "AI 对话服务未正确配置（缺少 API Key 或未启用）");
        }
        List<ChatMessage> conv = new ArrayList<>(messages);
        List<com.alibaba.fastjson2.JSONObject> tools = registry.buildToolDefs();

        for (int step = 0; step < props.getMaxIterations(); step++) {
            ChatCompletionResult result = agentClient.complete(conv, tools);
            if (!result.hasToolCalls()) {
                String answer = result.content();
                return answer == null ? "" : answer.trim();
            }
            // 把模型这一步的"想法 + 工具调用"原样回传
            conv.add(ChatMessage.assistantWithTools(result.content(), result.toolCalls()));
            // 执行每个工具调用，并把观察结果作为 tool 消息追加
            for (ToolCall tc : result.toolCalls()) {
                Map<String, Object> args = parseArgs(tc.arguments());
                String observation = registry.execute(tc.name(), args);
                log.debug("Agent 工具调用 {} -> {}", tc.name(), observation);
                conv.add(ChatMessage.tool(tc.id(), tc.name(), observation));
            }
        }
        throw new BizException(500, "AI 思考步数过多，请简化问题或稍后再试");
    }

    /** 将模型传入的 JSON 字符串参数解析为 Map（失败则视为空）。 */
    private Map<String, Object> parseArgs(String arguments) {
        if (arguments == null || arguments.isBlank()) {
            return Map.of();
        }
        try {
            return JSON.parseObject(arguments, Map.class);
        } catch (Exception e) {
            log.warn("工具参数解析失败: {}", arguments);
            return Map.of();
        }
    }
}
