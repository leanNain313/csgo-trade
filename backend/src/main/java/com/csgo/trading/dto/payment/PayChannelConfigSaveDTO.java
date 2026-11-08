package com.csgo.trading.dto.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 支付渠道配置保存请求。密钥不在此提交，仍由部署环境变量注入。
 */
@Data
@Schema(description = "支付渠道配置")
public class PayChannelConfigSaveDTO {
    /** 运行环境：SANDBOX / PRODUCTION */
    @NotBlank(message = "请选择运行环境")
    @Schema(description = "运行环境：SANDBOX / PRODUCTION")
    private String environment;
    /** 开放平台 AppID */
    @NotBlank(message = "请填写 AppID")
    @Schema(description = "开放平台 AppID")
    private String appId;
    /** 网关地址 */
    @NotBlank(message = "请填写网关地址")
    @Schema(description = "网关地址")
    private String gatewayUrl;
    /** 异步通知地址，公网可访问即可，http/https 均可 */
    @NotBlank(message = "请填写异步通知地址")
    @Schema(description = "异步通知地址")
    private String notifyUrl;
    /** 同步回跳地址 */
    @NotBlank(message = "请填写同步回跳地址")
    @Schema(description = "同步回跳地址")
    private String returnUrl;
    /** 签名算法，默认 RSA2 */
    @Schema(description = "签名算法，默认 RSA2")
    private String signType;
    /** 字符集，默认 UTF-8 */
    @Schema(description = "字符集，默认 UTF-8")
    private String charset;
    /** 应用私钥，留空表示不修改 */
    @Schema(description = "应用私钥，留空表示不修改已有密钥")
    private String appPrivateKey;
    /** 支付宝公钥，留空表示不修改 */
    @Schema(description = "支付宝公钥，留空表示不修改已有密钥")
    private String alipayPublicKey;
    /** 是否清空已保存的密钥并回退到环境变量 */
    @Schema(description = "是否清空已保存的密钥并回退到环境变量")
    private boolean clearKeys;
    /** 1 启用，0 停用 */
    @Schema(description = "1 启用，0 停用")
    private Integer enabled;
}
