package com.blog.modules.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 站点对话请求。
 */
@Data
@Schema(description = "AI 对话请求")
public class ChatRequest {

    @NotBlank(message = "消息内容不能为空")
    @Size(max = 2000, message = "消息过长（上限 2000 字）")
    @Schema(description = "用户本轮消息")
    private String message;

    @Schema(description = "会话 ID，不传则服务端自动生成")
    private String conversationId;
}
