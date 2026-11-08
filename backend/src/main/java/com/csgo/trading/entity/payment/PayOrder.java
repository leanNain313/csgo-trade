package com.csgo.trading.entity.payment;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商户支付订单，对应表 {@code pay_order}。
 * <p>
 * 订单号由系统生成，格式为 {@code yyyyMMdd} + 5 位当日 Redis 递增序号，数据库唯一键兜底碰撞。
 * 金额只由服务端按会员档位价格计算，不接受客户端传入。订单状态只允许通过条件更新迁移，
 * 保证异步通知重复到达时不会重复发放权益。
 * </p>
 */
@Data
@TableName("pay_order")
public class PayOrder {
    /** 已创建，未跳转支付 */
    public static final String STATUS_CREATED = "CREATED";
    /** 已展示支付页，等待买家付款 */
    public static final String STATUS_PAYING = "PAYING";
    /** 已确认收款并履约 */
    public static final String STATUS_PAID = "PAID";
    /** 已关闭，不可再支付 */
    public static final String STATUS_CLOSED = "CLOSED";
    /** 退款处理中 */
    public static final String STATUS_REFUNDING = "REFUNDING";
    /** 部分退款成功 */
    public static final String STATUS_PART_REFUNDED = "PART_REFUNDED";
    /** 全额退款成功 */
    public static final String STATUS_REFUNDED = "REFUNDED";

    /** 业务类型：会员档位订阅 */
    public static final String BUSINESS_MEMBER_PLAN = "MEMBER_PLAN";

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 商户订单号 */
    private String orderNo;
    /** 下单用户 ID */
    private Long userId;
    /** 会员等级编码 */
    private String planLevel;
    /** 购买月数 */
    private Integer durationMonths;
    /** 订单标题，传给支付宝 subject */
    private String subject;
    /** 订单金额（元） */
    private BigDecimal amount;
    /** 订单状态，取值见本类常量 */
    private String status;
    /** 支付超时时间 */
    private LocalDateTime expireTime;
    /** 支付成功时间 */
    private LocalDateTime paidTime;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
