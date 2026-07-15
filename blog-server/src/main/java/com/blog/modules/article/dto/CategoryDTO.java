package com.blog.modules.article.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "分类请求")
public class CategoryDTO {

    @NotBlank(message = "分类名不能为空")
    @Size(max = 50)
    private String name;

    @Size(max = 255)
    private String description;

    @Size(max = 255)
    private String coverImage;

    private Long parentId;
    private Integer sort;
}
