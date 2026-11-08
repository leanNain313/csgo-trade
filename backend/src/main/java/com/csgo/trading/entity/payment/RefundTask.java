package com.csgo.trading.entity.payment;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 待退款任务，对应表 {@code refund_task}。
 * <p>
 * 管理员在订单管理界面发起退款时只写入本表，真正的渠道退款由后台任务异步执行，
 * 失败后可重试。领取任务时用条件更新把状态从 PENDING 改为 PROCESSING，
 * 保证同一任务不会被多个线程重复执行。
 * </p>
 */
@Data
@TableName("refund_task")
public class RefundTask {
    /** 等待执行 */
    public static final String STATUS_PENDING = "PENDING";
    /** 正在执行 */
    public static final String STATUS_PROCESSING = "PROCESSING";
    /** 执行完成 */
    public static final String STATUS_DONE = "DONE";
    /** 执行失败，等待重试 */
    public static final String STATUS_FAILED = "FAILED";

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 任务号 */
    private String taskNo;
    /** 商户订单号 */
    private String orderNo;
    /** 申请退款金额（元） */
    private BigDecimal refundAmount;
    /** 退款原因 */
    private String reason;
    /** 发起管理员 ID */
    private Long operatorId;
    /** 任务状态，取值见本类常量 */
    private String status;
    /** 已尝试次数 */
    private Integer attemptCount;
    /** 下次重试时间 */
    private LocalDateTime nextRetryAt;
    /** 最近一次失败原因 */
    private String lastError;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
