package com.blog.modules.comment.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Schema(description = "评论VO")
public class CommentVO {

    private Long id;
    private Long articleId;
    private Long userId;
    private String nickname;
    private String email;
    private String website;
    private String avatar;
    private String content;
    private Long parentId;
    private Long replyUserId;
    private String replyNickname;
    private Integer status;
    private Integer likeCount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @Schema(description = "子回复列表")
    private List<CommentVO> children;
}
