package com.csgo.trading.service.user;

/**
 * 邮件发送服务接口，负责将验证码等通知投递至用户邮箱。
 * 当前主要用于 CSGO 饰品交易系统的账户注册与密码重置场景。
 */
public interface EmailService {
    /**
     * 发送邮箱验证码邮件，根据业务场景选择邮件主题与模板文案。
     * 正文由 {@code templates/email/verification-code.html} 渲染成 HTML，并附带纯文本备用版本，
     * 通过 Spring JavaMailSender 同步发送；验证码有效期取自 {@code email.code-expire-minutes}。
     * @param to 收件人邮箱地址
     * @param code 6 位数字验证码
     * @param purpose 业务用途标识：REGISTER（注册）、RESET_PASSWORD/FORGOT_PASSWORD（重置密码），其他按通用验证码处理
     * @throws RuntimeException 模板渲染失败或 SMTP 投递失败
     */
    void sendVerificationCode(String to, String code, String purpose);
}
