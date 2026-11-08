package com.csgo.trading.entity.payment;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 支付渠道配置，对应表 {@code pay_channel_config}。
 * <p>
 * 保存渠道标识、环境、AppID 与回调地址等元数据，以及用主密钥加密后的应用私钥与支付宝公钥。
 * 密钥密文只由后台写入，读取时也不回传前端；主密钥 {@code PAY_SECRET_KEY} 只在部署环境变量里，
 * 没有主密钥时只能用环境变量方式注入密钥。
 * </p>
 */
@Data
@TableName("pay_channel_config")
public class PayChannelConfig {
    /** 渠道编码：支付宝 */
    public static final String CHANNEL_ALIPAY = "ALIPAY";
    /** 沙箱环境 */
    public static final String ENV_SANDBOX = "SANDBOX";
    /** 正式环境 */
    public static final String ENV_PRODUCTION = "PRODUCTION";

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 渠道编码，取值见本类常量 */
    private String channelCode;
    /** 运行环境，取值见本类常量 */
    private String environment;
    /** 开放平台 AppID */
    private String appId;
    /** 网关地址 */
    private String gatewayUrl;
    /** 异步通知地址 */
    private String notifyUrl;
    /** 同步回跳地址 */
    private String returnUrl;
    /** 签名算法 */
    private String signType;
    /** 字符集 */
    private String charset;
    /** 应用私钥密文 */
    private String appPrivateKeyCipher;
    /** 支付宝公钥密文 */
    private String alipayPublicKeyCipher;
    /** 1 启用，0 停用 */
    private Integer enabled;
    /** 最后修改人 ID */
    private Long updatedBy;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
