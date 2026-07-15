package com.blog.modules.agent.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 站点对话服务：负责多轮记忆（Redis）、答案生成与 SSE 流式推送。
 */
public interface ChatService {

    /**
     * 发起一次对话（流式）。
     *
     * @param message         用户本轮消息
     * @param conversationId  会话 ID（为空时服务端生成）
     * @param userId          当前用户 ID（匿名访客为 null）
     * @return SseEmitter，前端消费 text/event-stream
     */
    SseEmitter chat(String message, String conversationId, Long userId);
}
