package com.blog.modules.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "更新个人资料")
public class UpdateProfileDTO {

    @Size(max = 30)
    @Schema(description = "昵称")
    private String nickname;

    @Size(max = 255)
    @Schema(description = "头像URL")
    private String avatar;

    @Size(max = 500)
    @Schema(description = "个人简介")
    private String bio;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "修改邮箱时，发往新邮箱的验证码")
    private String emailCode;
}
