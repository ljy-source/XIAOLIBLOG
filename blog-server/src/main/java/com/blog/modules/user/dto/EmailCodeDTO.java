package com.blog.modules.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
@Schema(description = "发送邮箱验证码请求")
public class EmailCodeDTO {

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Schema(description = "邮箱地址")
    private String email;

    @NotBlank(message = "验证码类型不能为空")
    @Pattern(regexp = "^(login|register|update-email)$", message = "验证码类型只能是 login、register 或 update-email")
    @Schema(description = "验证码类型：login-登录，register-注册，update-email-修改邮箱")
    private String type;
}