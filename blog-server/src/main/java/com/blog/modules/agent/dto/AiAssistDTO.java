package com.blog.modules.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * AI 写作辅助请求。
 */
@Data
public class AiAssistDTO {

    @Schema(description = "文章标题")
    @Size(max = 200, message = "标题过长")
    private String title;

    @Schema(description = "文章正文（Markdown）")
    @NotBlank(message = "正文内容不能为空")
    @Size(max = 8000, message = "正文过长，请控制在 8000 字以内")
    private String content;

    @Schema(description = "标签数量上限，默认 5")
    private Integer topN;

    @Schema(description = "翻译目标语言，如 en / ja / zh，默认 en")
    private String targetLang;
}
