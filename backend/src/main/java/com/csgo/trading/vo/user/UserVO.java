package com.csgo.trading.vo.user;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;
import com.csgo.trading.vo.system.IpLocationVO;

/**
 * 用户信息视图对象。
 * <p>
 * 返回给前端的用户概要信息，不含密码等敏感字段。
 * 登录成功时额外携带 JWT Token 及本次登录的 IP 归属地信息。
 * </p>
 */
@Data
@Schema(description = "用户信息视图对象")
public class UserVO {
    /** 用户主键 ID */
    @Schema(description = "用户主键 ID")
    private Long id;
    /** 用户名 */
    @Schema(description = "用户名")
    private String username;
    /** 用户邮箱 */
    @Schema(description = "用户邮箱")
    private String email;
    /** 用户角色，如 USER、ADMIN */
    @Schema(description = "用户角色，如 USER、ADMIN")
    private String role;
    /** 会员等级：FREE / PLUS / PRO */
    @Schema(description = "会员等级：FREE / PLUS / PRO")
    private String memberLevel;
    /** 会员到期时间 */
    @Schema(description = "会员到期时间")
    private java.time.LocalDateTime memberExpireTime;
    /** 用户角色编码集合 */
    @Schema(description = "用户角色编码集合")
    private java.util.List<String> roles;
    /** 用户权限码集合 */
    @Schema(description = "用户权限码集合")
    private java.util.List<String> permissions;
    /** JWT 认证令牌，仅登录接口返回 */
    @Schema(description = "JWT 认证令牌，仅登录接口返回")
    private String token;
    /** 登录时的客户端 IP 及归属地信息 */
    @Schema(description = "登录时的客户端 IP 及归属地信息")
    private IpLocationVO loginInfo;
}
