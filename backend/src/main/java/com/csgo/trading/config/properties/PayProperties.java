package com.csgo.trading.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 支付模块配置。
 * <p>
 * AppID、网关、回调地址与密钥密文由后台配置表维护；环境变量方式的应用私钥和支付宝公钥
 * 只在库中未保存密文时兜底使用。任何密钥都不写日志。密钥缺失时支付功能整体不可用，避免用错环境。
 * </p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "pay")
public class PayProperties {
    /** 支付总开关，关闭后不允许创建订单与拉起支付 */
    private boolean enabled = true;
    /** 订单支付超时时间（分钟） */
    private int orderExpireMinutes = 15;
    /** 应用私钥（PKCS8，无需头尾标记），来自环境变量 ALIPAY_APP_PRIVATE_KEY；库中未保存密文时使用 */
    private String appPrivateKey = "";
    /** 支付宝公钥，来自环境变量 ALIPAY_PUBLIC_KEY；库中未保存密文时使用 */
    private String alipayPublicKey = "";
    /**
     * 密钥加密主密码，来自环境变量 PAY_SECRET_KEY。
     * 用于加密落库的后台录入密钥，必须与数据库分开保管。
     * 留空时自动生成并复用主密钥文件，见 {@link #secretKeyFile}。
     */
    private String secretKey = "";
    /**
     * 未配置 PAY_SECRET_KEY 时，主密钥的保存位置。
     * 首次保存密钥时自动生成 32 字节随机主密钥并写入该文件，之后每次启动读取复用。
     * 生产环境建议改用环境变量注入，避免主密钥与数据库同机存放。
     */
    private String secretKeyFile = "./data/pay-master.key";
    /** 待支付订单超过该分钟数后由对账任务关闭 */
    private int closeAfterMinutes = 30;
    /** 退款结果未知时，多久之后重新查询（分钟） */
    private int refundQueryDelayMinutes = 3;
    /** 单笔订单最多购买的月数 */
    private int maxDurationMonths = 12;
}
