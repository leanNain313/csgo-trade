package com.csgo.trading.vo.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 支付渠道配置展示对象。密钥是否存在只用布尔位提示，不下发任何密钥内容。
 */
@Data
@Schema(description = "支付渠道配置")
public class PayChannelConfigVO {
    /** 渠道编码 */
    @Schema(description = "渠道编码")
    private String channelCode;
    /** 运行环境 */
    @Schema(description = "运行环境")
    private String environment;
    /** 开放平台 AppID */
    @Schema(description = "开放平台 AppID")
    private String appId;
    /** 网关地址 */
    @Schema(description = "网关地址")
    private String gatewayUrl;
    /** 异步通知地址 */
    @Schema(description = "异步通知地址")
    private String notifyUrl;
    /** 同步回跳地址 */
    @Schema(description = "同步回跳地址")
    private String returnUrl;
    /** 签名算法 */
    @Schema(description = "签名算法")
    private String signType;
    /** 字符集 */
    @Schema(description = "字符集")
    private String charset;
    /** 1 启用，0 停用 */
    @Schema(description = "1 启用，0 停用")
    private Integer enabled;
    /** 应用私钥是否已配置（库中密文或环境变量） */
    @Schema(description = "应用私钥是否已配置")
    private Boolean privateKeyConfigured;
    /** 支付宝公钥是否已配置（库中密文或环境变量） */
    @Schema(description = "支付宝公钥是否已配置")
    private Boolean publicKeyConfigured;
    /** 密钥来源：DATABASE 后台保存 / ENVIRONMENT 环境变量 / MIXED 部分来自后台 / NONE 未配置 */
    @Schema(description = "密钥来源")
    private String keySource;
    /** 是否已配置密钥加密主密码，未配置时会自动生成主密钥文件 */
    @Schema(description = "是否已配置密钥加密主密码")
    private Boolean secretKeyConfigured;
    /** 主密钥来源：ENVIRONMENT 环境变量 / FILE 本地主密钥文件 / NONE 不可用 */
    @Schema(description = "主密钥来源")
    private String secretKeySource;
    /** 当前配置是否已满足拉起支付的全部条件 */
    @Schema(description = "是否可以拉起支付")
    private Boolean ready;
    /** 未满足的条件列表，界面直接展示，避免配置齐全却忘记启用 */
    @Schema(description = "未满足的条件")
    private List<String> readyBlockers;
    /** 不影响下单但需关注的提醒项，例如回调地址仍是占位值 */
    @Schema(description = "提醒项")
    private List<String> readyWarnings;
    /** 最后修改人 ID */
    @Schema(description = "最后修改人 ID")
    private Long updatedBy;
    /** 更新时间 */
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
