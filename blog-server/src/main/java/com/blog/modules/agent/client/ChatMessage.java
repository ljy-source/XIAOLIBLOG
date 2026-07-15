package com.blog.modules.agent.client;

import lombok.Data;

import java.util.List;

/**
 * 对话消息。在基础 role/content 之上，额外支持 ReAct 循环所需的
 * 工具调用（assistant 端）与工具结果（tool 端）。
 */
@Data
public class ChatMessage {

    private String role;
    private String content;
    /** tool 角色消息对应的工具名称。 */
    private String name;
    /** tool 角色消息关联的工具调用 id。 */
    private String toolCallId;
    /** assistant 角色消息携带的工具调用列表。 */
    private List<ToolCall> toolCalls;

    public static ChatMessage system(String content) {
        return of("system", content);
    }

    public static ChatMessage user(String content) {
        return of("user", content);
    }

    public static ChatMessage assistant(String content) {
        return of("assistant", content);
    }

    private static ChatMessage of(String role, String content) {
        ChatMessage m = new ChatMessage();
        m.role = role;
        m.content = content;
        return m;
    }

    /** 携带工具调用的 assistant 消息（ReAct 循环中回传给模型）。 */
    public static ChatMessage assistantWithTools(String content, List<ToolCall> toolCalls) {
        ChatMessage m = new ChatMessage();
        m.role = "assistant";
        m.content = content; // 可能为 null
        m.toolCalls = toolCalls;
        return m;
    }

    /** 工具执行结果消息。 */
    public static ChatMessage tool(String toolCallId, String name, String content) {
        ChatMessage m = new ChatMessage();
        m.role = "tool";
        m.toolCallId = toolCallId;
        m.name = name;
        m.content = content;
        return m;
    }
}
