package com.csgo.trading.dto.user;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 管理员重置密码；newPassword 为空时使用默认 12345678。
 */
@Data
@Schema(description = "管理员重置密码；newPassword 为空时使用默认 12345678")
public class AdminUserResetPasswordDTO {
    /** 新密码，为空时由服务端使用默认密码 */
    @Schema(description = "新密码，为空时由服务端使用默认密码")
    private String newPassword;
}
