package com.csgo.trading.dto.user;

import lombok.Data;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用户重置密码请求 DTO。
 * <p>
 * 封装通过邮箱验证码重置登录密码时前端提交的参数，
 * 用于 {@code UserController} 的密码重置接口入参校验。
 * </p>
 */

@Data

@Schema(description = "用户重置密码请求 DTO")
public class UserResetPasswordDTO {

    /** 注册时绑定的邮箱地址，用于身份验证 */
    @Schema(description = "注册时绑定的邮箱地址，用于身份验证", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;
    /** 邮箱收到的验证码 */
    @Schema(description = "邮箱收到的验证码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "验证码不能为空")
    private String verificationCode;
    /** 用户设置的新登录密码（明文，服务端加密后存储） */
    @Schema(description = "用户设置的新登录密码（明文，服务端加密后存储）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "新密码不能为空")
    private String newPassword;
}
