package com.blog.modules.notification.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "通知VO")
public class NotificationVO {

    @Schema(description = "通知ID")
    private Long id;

    @Schema(description = "类型 1评论回复 2文章被评论 3文章被点赞 4新增关注")
    private Integer type;

    @Schema(description = "标题")
    private String title;

    @Schema(description = "正文")
    private String content;

    @Schema(description = "关联业务ID")
    private Long relatedId;

    @Schema(description = "触发者用户ID")
    private Long relatedUserId;

    @Schema(description = "0未读 1已读")
    private Integer isRead;

    @Schema(description = "触发者昵称")
    private String actorName;

    @Schema(description = "触发者头像")
    private String actorAvatar;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
