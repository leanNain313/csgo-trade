package com.csgo.trading.dto.user;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用户登录请求 DTO。
 * <p>
 * 封装用户登录时提交的用户名与密码，验证通过后返回 JWT Token
 * 及用户基本信息。
 * </p>
 */
@Data
@Schema(description = "用户登录请求 DTO")
public class UserLoginDTO {
    /** 登录用户名 */
    @Schema(description = "登录用户名", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "用户名不能为空")
    private String username;
    /** 登录密码（明文，服务端与加密密文比对） */
    @Schema(description = "登录密码（明文，服务端与加密密文比对）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "密码不能为空")
    private String password;
}
