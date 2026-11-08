package com.csgo.trading.entity.payment;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款流水，对应表 {@code refund_record}。
 * <p>
 * {@code refund_no} 映射支付宝的 {@code out_request_no}。一次退款失败后重试必须复用同一退款单号，
 * 因此该单号在创建记录时确定并保持唯一，重试只更新状态不换单号。
 * </p>
 */
@Data
@TableName("refund_record")
public class RefundRecord {
    /** 已提交渠道，结果未知 */
    public static final String STATUS_REQUESTED = "REQUESTED";
    /** 渠道处理中 */
    public static final String STATUS_PROCESSING = "PROCESSING";
    /** 退款成功 */
    public static final String STATUS_SUCCESS = "SUCCESS";
    /** 退款失败，可复用原单号重试 */
    public static final String STATUS_FAILED = "FAILED";

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 退款单号，映射 out_request_no */
    private String refundNo;
    /** 商户订单号 */
    private String orderNo;
    /** 渠道交易号 */
    private String providerTradeNo;
    /** 渠道退款号 */
    private String providerRefundNo;
    /** 退款金额（元） */
    private BigDecimal amount;
    /** 退款原因 */
    private String reason;
    /** 退款状态，取值见本类常量 */
    private String status;
    /** 发起退款的管理员 ID */
    private Long operatorId;
    /** 请求时间 */
    private LocalDateTime requestedAt;
    /** 完成时间 */
    private LocalDateTime completedAt;
    /** 渠道返回结果摘要 */
    private String resultPayload;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
