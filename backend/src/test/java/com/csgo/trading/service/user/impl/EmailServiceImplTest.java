package com.csgo.trading.service.user.impl;

import com.csgo.trading.config.properties.EmailProperties;
import jakarta.mail.BodyPart;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link EmailServiceImpl} 的模板渲染与投递测试。
 * <p>
 * 使用真实 Thymeleaf 模板 + Mock JavaMailSender，校验 HTML/纯文本双版本正文、
 * 场景文案、显示名与投递失败时的异常转换，全程不连 SMTP。
 * </p>
 */
class EmailServiceImplTest {

    private static final String FROM = "noreply@example.com";
    private static final String CODE = "654321";

    private JavaMailSender mailSender;
    private EmailServiceImpl service;

    /**
     * 构造内嵌模板引擎与模拟发信器的服务实例。
     */
    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage())
                .thenAnswer(invocation -> new MimeMessage(Session.getInstance(new Properties())));

        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCacheable(false);
        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);

        EmailProperties properties = new EmailProperties();
        properties.setFromName("CS:GO 饰品交易");
        properties.setBrandName("CS:GO 饰品交易");
        properties.setCodeExpireMinutes(7);
        properties.setSupportEmail("support@example.com");
        properties.setWebsiteUrl("http://example.com");

        service = new EmailServiceImpl(mailSender, templateEngine, properties);
        ReflectionTestUtils.setField(service, "from", FROM);
    }

    /**
     * 一次发送产生的正文，按内容类型分别取出。
     * @param plain 纯文本正文
     * @param html HTML 正文
     */
    private record Rendered(String plain, String html) {
    }

    /**
     * 捕获实际发出的邮件，序列化后重新解析，取出 HTML 与纯文本正文。
     * @return 双版本正文
     */
    private Rendered captureRendered() throws Exception {
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        MimeMessage sent = captor.getValue();
        sent.saveChanges();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        sent.writeTo(out);
        MimeMessage parsed = new MimeMessage(
                Session.getInstance(new Properties()),
                new ByteArrayInputStream(out.toByteArray()));

        Rendered rendered = collect(parsed.getContent());
        assertNotNull(rendered.html(), "邮件应包含 HTML 正文");
        assertNotNull(rendered.plain(), "邮件应包含纯文本备用正文");
        return rendered;
    }

    /**
     * 递归遍历 mixed/related/alternative 嵌套结构，按内容类型收集纯文本与 HTML 分段。
     * @param content MIME 内容
     * @return 已收集到的正文
     */
    private Rendered collect(Object content) throws MessagingException, IOException {
        if (!(content instanceof MimeMultipart multipart)) {
            return new Rendered(null, null);
        }
        String plain = null;
        String html = null;
        for (int i = 0; i < multipart.getCount(); i++) {
            BodyPart part = multipart.getBodyPart(i);
            Object partContent = part.getContent();
            if (partContent instanceof MimeMultipart nested) {
                Rendered child = collect(nested);
                plain = plain != null ? plain : child.plain();
                html = html != null ? html : child.html();
            } else if (part.isMimeType("text/html")) {
                html = html != null ? html : String.valueOf(partContent);
            } else if (part.isMimeType("text/plain")) {
                plain = plain != null ? plain : String.valueOf(partContent);
            }
        }
        return new Rendered(plain, html);
    }

    @Test
    @DisplayName("注册验证码邮件同时包含 HTML 与纯文本正文")
    void registerMailCarriesHtmlAndPlainText() throws Exception {
        service.sendVerificationCode("user@example.com", CODE, "REGISTER");

        Rendered rendered = captureRendered();

        assertTrue(rendered.plain().contains("您的CS:GO 饰品交易注册账号验证码是：" + CODE), "纯文本应含验证码");
        assertTrue(rendered.plain().contains("7 分钟内"), "纯文本有效期应取自配置");
        assertTrue(rendered.html().contains(CODE), "HTML 应含验证码");
        assertTrue(rendered.html().contains("注册账号"), "HTML 应含注册场景文案");
        assertTrue(rendered.html().contains("7 分钟内有效"), "HTML 有效期应与配置一致");
        assertFalse(rendered.html().contains("th:text"), "模板指令应已被 Thymeleaf 替换");
        assertFalse(rendered.html().contains("${"), "不应有未替换的表达式");
    }

    @Test
    @DisplayName("邮件主题、显示名与品牌信息按配置渲染")
    void subjectAndSenderUseConfiguredBrand() throws Exception {
        service.sendVerificationCode("user@example.com", CODE, "RESET_PASSWORD");

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        MimeMessage message = captor.getValue();

        assertEquals("【CS:GO 饰品交易】重置密码验证码", message.getSubject());
        InternetAddress from = (InternetAddress) message.getFrom()[0];
        assertEquals(FROM, from.getAddress(), "发件地址应取自 spring.mail.username");
        assertEquals("CS:GO 饰品交易", from.getPersonal(), "发件人应带显示名");
    }

    @Test
    @DisplayName("历史 FORGOT_PASSWORD 用途按重置密码场景发送")
    void forgotPasswordPurposeMapsToResetPassword() throws Exception {
        service.sendVerificationCode("user@example.com", CODE, "FORGOT_PASSWORD");

        assertTrue(captureRendered().html().contains("重置密码"), "FORGOT_PASSWORD 应复用重置密码文案");
    }

    @Test
    @DisplayName("未知用途回退到通用验证码文案")
    void unknownPurposeFallsBackToGeneric() throws Exception {
        service.sendVerificationCode("user@example.com", CODE, "SOMETHING_NEW");

        String html = captureRendered().html();

        assertTrue(html.contains("身份验证"), "未知用途应回退到身份验证文案");
        assertTrue(html.contains(CODE));
    }

    @Test
    @DisplayName("SMTP 投递失败转换为可读运行时异常")
    void mailFailureIsWrappedAsRuntimeException() {
        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(MimeMessage.class));

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> service.sendVerificationCode("user@example.com", CODE, "REGISTER"));

        assertEquals("验证码邮件发送失败，请稍后重试", error.getMessage());
    }
}
