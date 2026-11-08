package com.csgo.trading.entity.payment;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付或对账异常，对应表 {@code pay_exception}。
 * <p>
 * 保存本地订单与支付渠道状态、金额的差异以及人工处理结论。发现异常只记录并告警，
 * 不自动把本地订单改成已支付或自动履约。
 * </p>
 */
@Data
@TableName("pay_exception")
public class PayException {
    /** 待处理 */
    public static final String STATUS_OPEN = "OPEN";
    /** 处理中 */
    public static final String STATUS_PROCESSING = "PROCESSING";
    /** 已解决 */
    public static final String STATUS_RESOLVED = "RESOLVED";
    /** 确认为无需处理 */
    public static final String STATUS_IGNORED = "IGNORED";

    /** 异步通知验签失败 */
    public static final String TYPE_SIGN_INVALID = "SIGN_INVALID";
    /** 通知里的 app_id 与本地配置不一致 */
    public static final String TYPE_APP_ID_MISMATCH = "APP_ID_MISMATCH";
    /** 渠道通知或查询的金额与订单金额不一致 */
    public static final String TYPE_AMOUNT_MISMATCH = "AMOUNT_MISMATCH";
    /** 渠道返回了本地不存在的订单 */
    public static final String TYPE_UNKNOWN_ORDER = "UNKNOWN_ORDER";
    /** 订单已关闭但渠道确认收款成功 */
    public static final String TYPE_PAID_AFTER_CLOSED = "PAID_AFTER_CLOSED";
    /** 对账时发现本地与渠道状态不一致 */
    public static final String TYPE_RECONCILE_DIFF = "RECONCILE_DIFF";
    /** 退款金额超过可退余额 */
    public static final String TYPE_REFUND_OVERFLOW = "REFUND_OVERFLOW";
    /** 渠道调用异常 */
    public static final String TYPE_CHANNEL_ERROR = "CHANNEL_ERROR";

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 异常编号 */
    private String exceptionNo;
    /** 商户订单号 */
    private String orderNo;
    /** 支付流水主键 */
    private Long payRecordId;
    /** 退款流水主键 */
    private Long refundRecordId;
    /** 异常类型 */
    private String exceptionType;
    /** 预期金额 */
    private BigDecimal expectedAmount;
    /** 渠道实际金额 */
    private BigDecimal actualAmount;
    /** 差异详情 JSON */
    private String details;
    /** 异常处理状态，取值见本类常量 */
    private String status;
    /** 处理结论 */
    private String resolution;
    /** 处理管理员 ID */
    private Long resolvedBy;
    /** 处理时间 */
    private LocalDateTime resolvedAt;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
