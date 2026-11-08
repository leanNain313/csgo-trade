package com.csgo.trading.vo.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商户订单展示信息。支付页轮询与后台订单管理共用。
 */
@Data
@Schema(description = "商户订单")
public class PayOrderVO {
    /** 主键 */
    @Schema(description = "主键")
    private Long id;
    /** 商户订单号 */
    @Schema(description = "商户订单号")
    private String orderNo;
    /** 下单用户 ID */
    @Schema(description = "下单用户 ID")
    private Long userId;
    /** 用户名，仅后台返回 */
    @Schema(description = "用户名")
    private String username;
    /** 会员等级编码 */
    @Schema(description = "会员等级编码")
    private String planLevel;
    /** 购买月数 */
    @Schema(description = "购买月数")
    private Integer durationMonths;
    /** 订单标题 */
    @Schema(description = "订单标题")
    private String subject;
    /** 订单金额 */
    @Schema(description = "订单金额")
    private BigDecimal amount;
    /** 已成功退款金额 */
    @Schema(description = "已成功退款金额")
    private BigDecimal refundedAmount;
    /** 可退金额 */
    @Schema(description = "可退金额")
    private BigDecimal refundableAmount;
    /** 订单状态编码 */
    @Schema(description = "订单状态编码")
    private String status;
    /** 订单状态说明 */
    @Schema(description = "订单状态说明")
    private String statusText;
    /** 支付超时时间 */
    @Schema(description = "支付超时时间")
    private LocalDateTime expireTime;
    /** 支付成功时间 */
    @Schema(description = "支付成功时间")
    private LocalDateTime paidTime;
    /** 创建时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
