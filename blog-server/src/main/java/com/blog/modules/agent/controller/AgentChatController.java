package com.blog.modules.agent.controller;

import com.blog.common.ratelimit.RateLimit;
import com.blog.modules.agent.dto.ChatRequest;
import com.blog.modules.agent.service.ChatService;
import com.blog.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 站点 AI 对话（SSE 流式）。路径 {@code /api/v1/agent/chat}。
 *
 * <p>鉴权策略由 SecurityConfig 依据 {@code blog.agent.public-chat} 决定：
 * 关闭时仅登录用户可用；开启时访客也可用（建议配合限流）。</p>
 */
@Tag(name = "AI 对话")
@RestController
@RequestMapping("/api/v1/agent")
@RequiredArgsConstructor
@Slf4j
public class AgentChatController {

    private final ChatService chatService;

    @Operation(summary = "站点 AI 对话（SSE 流式）")
    @RateLimit(name = "agent-chat", by = "ip-user", limit = 10, window = 60,
            message = "对话请求过于频繁，请稍后再试")
    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@RequestBody ChatRequest req) {
        Long uid = null;
        try {
            uid = SecurityUtil.getCurrentUserId();
        } catch (Exception ignored) {
            // 访客（未登录）时 uid 为 null，记忆按 conversationId 隔离
        }
        return chatService.chat(req.getMessage(), req.getConversationId(), uid);
    }
}
