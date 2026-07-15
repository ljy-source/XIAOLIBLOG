package com.blog.modules.article.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "分类VO")
public class CategoryVO {
    private Long id;
    private String name;
    private String description;
    private String coverImage;
    private Long parentId;
    private Integer sort;
    private Integer articleCount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
