package com.blog.modules.article.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "文章查询")
public class ArticleQueryDTO {

    @Schema(description = "页码", example = "1")
    private long pageNum = 1;

    @Schema(description = "每页大小", example = "10")
    private long pageSize = 10;

    @Schema(description = "关键词 (标题)")
    private String keyword;

    @Schema(description = "分类ID")
    private Long categoryId;

    @Schema(description = "标签ID")
    private Long tagId;

    @Schema(description = "状态: 0草稿 1已发布 2已下架 3待审核, 不传=全部")
    private Integer status;

    @Schema(description = "作者ID")
    private Long userId;

    @Schema(description = "排序: create_time_desc|view_count_desc|like_count_desc")
    private String orderBy;
}
