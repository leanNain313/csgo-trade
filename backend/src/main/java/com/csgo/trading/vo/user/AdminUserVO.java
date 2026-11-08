package com.csgo.trading.vo.user;

import lombok.Data;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 管理员用户列表视图（不含密码）。
 */
@Data
@Schema(description = "管理员用户列表视图（不含密码）")
public class AdminUserVO {
    /** 用户主键 ID */
    @Schema(description = "用户主键 ID")
    private Long id;
    /** 用户名 */
    @Schema(description = "用户名")
    private String username;
    /** 邮箱 */
    @Schema(description = "邮箱")
    private String email;
    /** 角色，USER 或 ADMIN（主角色，完整分配见 RBAC） */
    @Schema(description = "角色，USER 或 ADMIN")
    private String role;
    /** 会员等级 */
    @Schema(description = "会员等级")
    private String memberLevel;
    /** 会员到期时间 */
    @Schema(description = "会员到期时间")
    private LocalDateTime memberExpireTime;
    /** 状态，1 启用，0 禁用 */
    @Schema(description = "状态，1 启用，0 禁用")
    private Integer status;
    /** 创建时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    /** 更新时间 */
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
