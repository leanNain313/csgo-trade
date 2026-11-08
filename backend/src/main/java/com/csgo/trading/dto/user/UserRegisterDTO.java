package com.csgo.trading.dto.user;

import lombok.Data;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用户注册请求 DTO。
 * <p>
 * 封装新用户注册时前端提交的账号信息，包含用户名、密码、邮箱及验证码，
 * 经校验通过后创建 {@link com.csgo.trading.entity.user.User} 记录。
 * </p>
 */

@Data

@Schema(description = "用户注册请求 DTO")
public class UserRegisterDTO {

    /** 期望使用的登录用户名，系统内不可重复 */
    @Schema(description = "期望使用的登录用户名，系统内不可重复", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "用户名不能为空")
    private String username;
    /** 登录密码（明文，服务端加密后存储） */
    @Schema(description = "登录密码（明文，服务端加密后存储）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "密码不能为空")
    private String password;
    /** 用户邮箱，用于接收验证码及后续密码重置 */
    @Schema(description = "用户邮箱，用于接收验证码及后续密码重置", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;
    /** 邮箱收到的注册验证码 */
    @Schema(description = "邮箱收到的注册验证码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "验证码不能为空")
    private String verificationCode;
}
