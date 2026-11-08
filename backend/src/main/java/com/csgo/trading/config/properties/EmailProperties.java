package com.csgo.trading.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 邮件通知配置，供验证码邮件模板渲染使用。
 * <p>
 * 发件邮箱账号与授权码沿用 {@code spring.mail.*}；这里只放模板里的品牌信息与验证码有效期，
 * 其中 {@code codeExpireMinutes} 同时决定 Redis 中验证码的 TTL，避免文案与过期时间不一致。
 * </p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "email")
public class EmailProperties {
    /** 发件人显示名，出现在收件箱发件人一栏。 */
    private String fromName = "CS:GO 饰品交易";
    /** 品牌名，渲染到邮件标题与页脚。 */
    private String brandName = "CS:GO 饰品交易";
    /** 验证码有效期（分钟），同时作为验证码 Redis TTL。 */
    private int codeExpireMinutes = 5;
    /** 客服邮箱，展示在邮件底部，留空则不显示该行。 */
    private String supportEmail = "";
    /** 站点首页地址，邮件顶部品牌链接与底部按钮使用，留空则不渲染按钮。 */
    private String websiteUrl = "";
}
