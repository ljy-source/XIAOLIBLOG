package com.blog.modules.article.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "文章保存请求")
public class ArticleSaveDTO {

    @NotBlank(message = "标题不能为空")
    @Size(max = 200)
    @Schema(description = "标题", requiredMode = Schema.RequiredMode.REQUIRED)
    private String title;

    @Size(max = 500)
    @Schema(description = "摘要")
    private String summary;

    @Schema(description = "Markdown正文")
    private String content;

    @Schema(description = "封面图")
    private String coverImage;

    @Schema(description = "图片列表(多图帖子)")
    private List<String> images;

    @Schema(description = "视频URL")
    private String videoUrl;

    @Schema(description = "分类ID")
    private Long categoryId;

    @Schema(description = "标签ID列表")
    private List<Long> tagIds;

    @Schema(description = "标签名列表（用户发帖时按名新建，后端自动创建不存在的标签）")
    private List<String> tagNames;




    @Schema(description = "文章类型: 0纯文字 1图片 2视频")
    private Integer type;

    @Schema(description = "状态: 0草稿 1已发布 2已下架 3待审核")
    private Integer status;

    @Schema(description = "是否置顶")
    private Integer isTop;

    @Schema(description = "是否精华")
    private Integer isFeatured;
}
