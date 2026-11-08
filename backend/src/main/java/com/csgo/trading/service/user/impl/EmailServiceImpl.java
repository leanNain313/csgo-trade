package com.csgo.trading.service.user.impl;

import cn.hutool.core.util.DesensitizedUtil;
import com.csgo.trading.config.properties.EmailProperties;
import com.csgo.trading.service.user.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * 邮件发送服务实现，用 Thymeleaf 渲染 {@code templates/email/verification-code.html}
 * 并以 HTML + 纯文本双版本投递验证码邮件。
 * <p>
 * 发件地址取自 {@code spring.mail.username}（QQ 邮箱要求与登录账号一致），显示名、品牌与有效期取自
 * {@link EmailProperties}。正文由模板渲染，不要在 Java 里拼 HTML。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    /** 验证码邮件模板，相对 classpath:/templates/ 的路径。 */
    private static final String VERIFICATION_TEMPLATE = "email/verification-code";
    private static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final EmailProperties emailProperties;

    @Value("${spring.mail.username}")
    private String from;

    /**
     * 渲染模板并发送 HTML 验证码邮件，同时附带纯文本备用正文。
     * @param to 收件人邮箱
     * @param code 6 位数字验证码
     * @param purpose REGISTER、RESET_PASSWORD/FORGOT_PASSWORD 或其他
     * @throws RuntimeException 模板渲染失败或 SMTP 投递失败
     */
    @Override
    public void sendVerificationCode(String to, String code, String purpose) {
        Purpose meta = Purpose.of(purpose);
        int expireMinutes = emailProperties.getCodeExpireMinutes();
        String requestTime = TIME_FORMATTER.format(ZonedDateTime.now(DISPLAY_ZONE));
        String subject = "【" + emailProperties.getBrandName() + "】" + meta.subjectLabel();

        Context context = new Context(Locale.CHINA);
        context.setVariable("code", code);
        context.setVariable("purposeLabel", meta.bodyLabel());
        context.setVariable("brandName", emailProperties.getBrandName());
        context.setVariable("expireMinutes", expireMinutes);
        context.setVariable("supportEmail", emailProperties.getSupportEmail());
        context.setVariable("websiteUrl", emailProperties.getWebsiteUrl());
        context.setVariable("requestTime", requestTime);
        context.setVariable("year", ZonedDateTime.now(DISPLAY_ZONE).getYear());

        String html;
        try {
            html = templateEngine.process(VERIFICATION_TEMPLATE, context);
        } catch (RuntimeException e) {
            log.error("验证码邮件模板渲染失败 template={} purpose={}", VERIFICATION_TEMPLATE, meta.name(), e);
            throw new RuntimeException("验证码邮件模板渲染失败", e);
        }
        String plain = buildPlainText(meta, code, expireMinutes, requestTime);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(buildFromAddress());
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(plain, html);
            mailSender.send(message);
            log.info("验证码邮件已发送 purpose={} to={}", meta.name(), DesensitizedUtil.email(to));
        } catch (MessagingException | UnsupportedEncodingException | MailException e) {
            log.error("验证码邮件发送失败 purpose={} to={} reason={}", meta.name(), DesensitizedUtil.email(to), e.getMessage(), e);
            throw new RuntimeException("验证码邮件发送失败，请稍后重试", e);
        }
    }

    /**
     * 构造带显示名的发件人，显示名在主流客户端里替代原始邮箱地址。
     * @return 发件人地址
     * @throws UnsupportedEncodingException 显示名编码异常
     */
    private InternetAddress buildFromAddress() throws UnsupportedEncodingException {
        return new InternetAddress(from, emailProperties.getFromName(), StandardCharsets.UTF_8.name());
    }

    /**
     * 生成不支持 HTML 的客户端使用的纯文本正文。
     * @param meta 业务场景文案
     * @param code 验证码
     * @param expireMinutes 有效期分钟数
     * @param requestTime 请求时间
     * @return 纯文本正文
     */
    private String buildPlainText(Purpose meta, String code, int expireMinutes, String requestTime) {
        StringBuilder text = new StringBuilder()
                .append("您的").append(emailProperties.getBrandName()).append(meta.bodyLabel()).append("验证码是：").append(code).append('\n')
                .append('\n')
                .append("请在 ").append(expireMinutes).append(" 分钟内完成验证，验证码仅可使用一次。\n")
                .append("请求时间：").append(requestTime).append("（北京时间）\n")
                .append('\n')
                .append("官方任何人员都不会向您索要验证码，若不是您本人操作请忽略本邮件并及时修改密码。\n");
        String supportEmail = emailProperties.getSupportEmail();
        if (supportEmail != null && !supportEmail.isBlank()) {
            text.append("如有疑问，请联系 ").append(supportEmail).append('\n');
        }
        return text.append("—— ").append(emailProperties.getBrandName()).append("（系统自动发送，请勿直接回复）").toString();
    }

    /**
     * 验证码邮件场景文案。未知用途统一回退到通用验证码，避免调用方新增类型时抛错。
     */
    private enum Purpose {
        REGISTER("注册账号", "注册验证码"),
        RESET_PASSWORD("重置密码", "重置密码验证码"),
        OTHER("身份验证", "验证码");

        private final String bodyLabel;
        private final String subjectLabel;

        Purpose(String bodyLabel, String subjectLabel) {
            this.bodyLabel = bodyLabel;
            this.subjectLabel = subjectLabel;
        }

        String bodyLabel() {
            return bodyLabel;
        }

        String subjectLabel() {
            return subjectLabel;
        }

        /**
         * 按业务用途标识解析场景，兼容历史传入的 FORGOT_PASSWORD。
         * @param purpose 业务用途标识，可为空
         * @return 对应场景，未匹配时返回 {@link #OTHER}
         */
        static Purpose of(String purpose) {
            if (purpose == null) {
                return OTHER;
            }
            return switch (purpose.trim().toUpperCase(Locale.ROOT)) {
                case "REGISTER" -> REGISTER;
                case "RESET_PASSWORD", "FORGOT_PASSWORD" -> RESET_PASSWORD;
                default -> OTHER;
            };
        }
    }
}
