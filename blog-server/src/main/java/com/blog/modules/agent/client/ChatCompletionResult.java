package com.blog.modules.agent.client;

import java.util.List;

/**
 * 一次对话补全的结果。
 *
 * @param content      模型文本回复（当存在工具调用时可能为 null）
 * @param toolCalls    模型请求执行的工具调用列表
 * @param finishReason 终止原因：stop / tool_calls / length 等
 */
public record ChatCompletionResult(String content, List<ToolCall> toolCalls, String finishReason) {

    /** 模型是否要求调用工具。 */
    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }
}
