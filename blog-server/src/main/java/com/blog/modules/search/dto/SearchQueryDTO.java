package com.blog.modules.search.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "搜索查询（关键词 + 多维筛选）")
public class SearchQueryDTO {

    @Schema(description = "页码", example = "1")
    private long pageNum = 1;

    @Schema(description = "每页大小", example = "10")
    private long pageSize = 10;

    @Schema(description = "关键词（匹配标题/摘要/正文）；为空时按其余筛选条件浏览")
    private String keyword;

    @Schema(description = "分类ID")
    private Long categoryId;

    @Schema(description = "标签ID")
    private Long tagId;

    @Schema(description = "排序: create_time_desc|view_count_desc|like_count_desc")
    private String orderBy;

    @Schema(description = "发布时间起始 (yyyy-MM-dd)，含当日")
    private String startTime;

    @Schema(description = "发布时间截止 (yyyy-MM-dd)，含当日")
    private String endTime;
}
