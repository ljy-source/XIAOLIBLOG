package com.blog.modules.comment.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "我点赞的评论VO")
public class CommentLikeVO {

    @Schema(description = "评论ID")
    private Long commentId;

    @Schema(description = "评论内容")
    private String content;

    @Schema(description = "所属文章ID")
    private Long articleId;

    @Schema(description = "所属文章标题")
    private String articleTitle;

    @Schema(description = "所属文章封面")
    private String articleCover;

    @Schema(description = "点赞时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime likeTime;
}
