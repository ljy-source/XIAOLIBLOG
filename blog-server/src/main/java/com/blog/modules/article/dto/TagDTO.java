package com.blog.modules.article.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "标签请求")
public class TagDTO {

    @NotBlank(message = "标签名不能为空")
    @Size(max = 50)
    private String name;

    @Size(max = 20)
    private String color;

    @Size(max = 255)
    private String description;
}
