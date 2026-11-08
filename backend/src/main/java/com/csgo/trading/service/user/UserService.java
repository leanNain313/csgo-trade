package com.csgo.trading.service.user;

import com.csgo.trading.dto.user.UserLoginDTO;
import com.csgo.trading.dto.user.UserRegisterDTO;
import com.csgo.trading.dto.user.UserResetPasswordDTO;
import com.csgo.trading.vo.user.UserVO;

/**
 * CSGO 饰品交易记账系统的用户账户服务接口。
 * 负责用户注册、登录、资料查询及密码重置等账户生命周期管理，是饰品库存与交易记录的数据隔离边界（按 userId 归属）。
 */
public interface UserService {
    /**
     * 注册新用户账户，用于首次使用饰品购入/卖出记账功能前完成身份创建。
     * 校验邮箱验证码有效性、用户名与邮箱唯一性后，以 MD5 加密存储密码并写入用户表，默认角色为普通用户。
     * @param dto 注册信息，包含用户名、密码、邮箱及 REGISTER 类型邮箱验证码
     * @return 含 JWT 访问令牌的用户视图，供前端后续请求携带鉴权
     * @throws RuntimeException 验证码错误或已过期；用户名已存在；邮箱已被注册
     */
    UserVO register(UserRegisterDTO dto);

    /**
     * 用户登录，验证凭证后签发 JWT 令牌以访问个人饰品库存与交易数据。
     * 按用户名查询用户记录，比对 MD5 加密后的密码是否一致。
     * @param dto 登录凭证，包含用户名与明文密码
     * @return 含 JWT 令牌的用户视图
     * @throws RuntimeException 用户名或密码错误（用户不存在或密码不匹配时统一提示，避免泄露账户信息）
     */
    UserVO login(UserLoginDTO dto);

    /**
     * 获取当前用户的个人资料，用于设置页或头部展示用户名、邮箱与角色。
     * 不返回 JWT 令牌，仅返回持久化的账户基本信息。
     * @param userId 当前登录用户的唯一标识
     * @return 用户资料视图（id、用户名、邮箱、角色）
     * @throws RuntimeException 用户不存在
     */
    UserVO getProfile(Long userId);

    /**
     * 通过邮箱验证码重置登录密码，用于用户忘记密码后的自助恢复。
     * 校验 RESET_PASSWORD 类型验证码后，按邮箱定位用户并更新 MD5 加密后的新密码。
     * @param dto 重置信息，包含邮箱、新密码及 RESET_PASSWORD 类型验证码
     * @throws RuntimeException 验证码错误或已过期；该邮箱未注册
     */
    void resetPassword(UserResetPasswordDTO dto);
}
