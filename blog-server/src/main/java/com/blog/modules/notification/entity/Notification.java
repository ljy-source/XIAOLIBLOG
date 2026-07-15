package com.blog.modules.notification.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 站内通知（评论回复 / 文章被评论 / 文章被点赞 / 新增关注）
 */
@Data
@TableName("blog_notification")
public class Notification implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 接收者 */
    private Long userId;

    /** 1评论回复 2文章被评论 3文章被点赞 4新增关注 */
    private Integer type;

    private String title;
    private String content;

    /** 关联业务ID（评论ID / 文章ID） */
    private Long relatedId;

    /** 触发者用户ID（游客为 NULL） */
    private Long relatedUserId;

    /** 0未读 1已读 */
    private Integer isRead;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
