package com.csgo.trading.entity.payment;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付流水，对应表 {@code pay_record}。
 * <p>
 * 一笔订单在渠道侧对应一条商户交易号 {@code out_trade_no}，支付宝交易号唯一。
 * {@code notify_payload} 保存已验签的异步通知原文，属于敏感数据，只允许后台受控查看。
 * </p>
 */
@Data
@TableName("pay_record")
public class PayRecord {
    /** 等待买家付款 */
    public static final String STATUS_WAIT_BUYER_PAY = "WAIT_BUYER_PAY";
    /** 交易成功 */
    public static final String STATUS_SUCCESS = "SUCCESS";
    /** 交易已关闭 */
    public static final String STATUS_CLOSED = "CLOSED";
    /** 金额或状态与本地不一致，需要人工处理 */
    public static final String STATUS_ABNORMAL = "ABNORMAL";

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 商户订单号 */
    private String orderNo;
    /** 支付渠道编码 */
    private String channel;
    /** 渠道侧商户交易号 */
    private String outTradeNo;
    /** 渠道交易号（支付宝 trade_no） */
    private String providerTradeNo;
    /** 实收金额（元） */
    private BigDecimal amount;
    /** 流水状态，取值见本类常量 */
    private String status;
    /** 已验签的异步通知报文 */
    private String notifyPayload;
    /** 渠道确认的收款时间 */
    private LocalDateTime paidAt;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
