package com.blog.modules.agent.service;

import com.blog.modules.agent.client.ChatMessage;

import java.util.List;

/**
 * Agent 编排服务：运行 ReAct 循环，让模型自主决定「是否调用工具、调用哪个、传什么参数」，
 * 直到产出终态答案。这是区别于薄封装「真·Agent」的核心。
 */
public interface AgentService {

    /**
     * 运行 ReAct 循环，返回最终文本答案。
     *
     * @param messages 已组装好的对话消息（含 system / history / 当前 user 消息）
     */
    String run(List<ChatMessage> messages);
}
