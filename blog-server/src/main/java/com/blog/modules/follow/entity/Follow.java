package com.blog.modules.follow.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 关注关系：user_id 关注了 author_id
 */
@Data
@TableName("blog_follow")
public class Follow implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关注者（粉丝） */
    private Long userId;

    /** 被关注作者 */
    private Long authorId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
