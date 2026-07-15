package com.blog.modules.agent.client;

/**
 * 一次工具调用描述（来自 OpenAI 兼容协议的 tool_calls 字段）。
 *
 * @param id        工具调用唯一 id，回传 tool 消息时要用它关联
 * @param name      工具名称
 * @param arguments 工具入参（JSON 字符串）
 */
public record ToolCall(String id, String name, String arguments) {
}
