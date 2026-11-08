package com.csgo.trading.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 管理员创建用户请求。
 */
@Data
@Schema(description = "管理员创建用户请求")
public class AdminUserCreateDTO {
    /** 登录用户名 */
    @Schema(description = "登录用户名", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "用户名不能为空")
    @Size(max = 50)
    private String username;
    /** 初始密码，明文提交，服务端加密保存 */
    @Schema(description = "初始密码，明文提交，服务端加密保存", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 64)
    private String password;
    /** 邮箱，可空 */
    @Schema(description = "邮箱，可空")
    @Email(message = "邮箱格式不正确")
    private String email;
    /** USER 或 ADMIN，默认 USER */
    @Schema(description = "USER 或 ADMIN，默认 USER")
    private String role;
}
