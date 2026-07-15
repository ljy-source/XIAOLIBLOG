package com.blog.modules.comment.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "评论举报VO")
public class CommentReportVO {

    @Schema(description = "举报ID")
    private Long id;

    @Schema(description = "被举报评论ID")
    private Long commentId;

    @Schema(description = "举报理由")
    private String reason;

    @Schema(description = "0待处理 1已处理 2已驳回")
    private Integer status;

    @Schema(description = "被举报评论内容摘要")
    private String commentContent;

    @Schema(description = "举报人昵称")
    private String reporterName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
