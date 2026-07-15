package com.blog.modules.comment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "发表评论请求")
public class CommentSaveDTO {

    @NotNull(message = "文章ID不能为空")
    @Schema(description = "文章ID")
    private Long articleId;

    @Schema(description = "昵称 (登录用户可省略, 由后端从 user 取; 游客必填, 在 service 层校验)")
    private String nickname;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "个人网站")
    private String website;

    @NotBlank(message = "内容不能为空")
    @Size(max = 1000)
    @Schema(description = "评论内容")
    private String content;

    @Schema(description = "父评论ID, 0=顶层")
    private Long parentId;

    @Schema(description = "回复目标用户ID")
    private Long replyUserId;

    @Schema(description = "回复目标昵称")
    private String replyNickname;
}
