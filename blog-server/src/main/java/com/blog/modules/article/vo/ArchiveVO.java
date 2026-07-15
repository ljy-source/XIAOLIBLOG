package com.blog.modules.article.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "归档VO")
public class ArchiveVO {

    @Schema(description = "年份")
    private Integer year;

    @Schema(description = "月份")
    private Integer month;

    @Schema(description = "该月文章数")
    private Integer count;

    @Schema(description = "文章列表")
    private List<ArticleVO> articles;
}
