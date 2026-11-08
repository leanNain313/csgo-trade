package com.csgo.trading.service.user;

/**
 * 邮箱验证码服务接口，为 CSGO 饰品交易系统的注册与密码重置提供二次校验能力。
 * 验证码通过 Redis 存储并设 TTL，配合发送频率与 IP 日限额防止滥用邮件通道。
 */
public interface VerificationCodeService {
    /**
     * 向指定邮箱发送 6 位数字验证码，用于注册或重置密码前的身份确认。
     * 生成随机验证码写入 Redis（5 分钟有效），设置 60 秒重发冷却与单 IP 每日 10 次上限后调用邮件服务发送。
     * @param email 接收验证码的注册/绑定邮箱
     * @param type 业务场景类型，如 REGISTER（注册）或 RESET_PASSWORD（重置密码），决定 Redis 键前缀与邮件标题
     * @param clientIp 发起请求的客户端 IP，用于统计当日发送次数（键 email:daily:{ip}）
     * @throws RuntimeException 60 秒内重复发送；该 IP 当日发送次数已达 10 次上限
     */
    void sendCode(String email, String type, String clientIp);

    /**
     * 校验邮箱验证码是否与 Redis 中存储的一致，校验成功后立即删除以防重复使用。
     * 用于注册、重置密码等写操作前的门禁校验。
     * @param email 待校验的邮箱地址
     * @param type 业务场景类型，须与发送时一致（REGISTER / RESET_PASSWORD）
     * @param code 用户输入的 6 位数字验证码
     * @return true 表示验证码正确且已消费；false 表示不存在、已过期或输入错误
     */
    boolean verify(String email, String type, String code);
}
