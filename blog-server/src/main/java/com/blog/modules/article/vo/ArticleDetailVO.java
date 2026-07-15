package com.blog.modules.article.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Schema(description = "文章详情VO")
public class ArticleDetailVO extends ArticleVO {

    @Schema(description = "Markdown正文")
    private String content;

    @Schema(description = "HTML渲染内容")
    private String htmlContent;

    @Schema(description = "图片列表")
    private List<String> images;

    @Schema(description = "视频URL")
    private String videoUrl;

    @Schema(description = "作者ID")
    private Long authorId;

    @Schema(description = "上一篇文章ID")
    private Long prevId;

    @Schema(description = "上一篇文章标题")
    private String prevTitle;

    @Schema(description = "下一篇文章ID")
    private Long nextId;

    @Schema(description = "下一篇文章标题")
    private String nextTitle;

    @Schema(description = "当前用户是否已点赞")
    private Boolean liked;

    @Schema(description = "当前用户是否已收藏")
    private Boolean collected;

    @Schema(description = "是否为作者本人预览（草稿/待审核，仅作者本人可见）")
    private Boolean preview;
}
