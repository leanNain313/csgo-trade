package com.csgo.trading.entity.member;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会员订阅记录，对应表 {@code member_subscription}。
 * <p>
 * 每次开通、续期、升级都会写一条记录，用于审计与追溯。用户当前的会员状态以
 * {@code user.member_level} 与 {@code user.member_expire_time} 为准。
 * </p>
 */
@Data
@TableName("member_subscription")
public class MemberSubscription {
    /** 来源：兑换码 */
    public static final String SOURCE_REDEEM = "REDEEM";
    /** 来源：管理员授权 */
    public static final String SOURCE_ADMIN = "ADMIN";
    /** 来源：在线支付（预留） */
    public static final String SOURCE_PAY = "PAY";

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 用户 ID */
    private Long userId;
    /** 生效等级 */
    private String level;
    /** 生效开始时间 */
    private LocalDateTime startTime;
    /** 生效结束时间 */
    private LocalDateTime endTime;
    /** {@link #SOURCE_REDEEM} / {@link #SOURCE_ADMIN} / {@link #SOURCE_PAY} */
    private String source;
    /** 兑换码 ID */
    private Long codeId;
    /** 操作管理员 ID */
    private Long operatorId;
    /** 备注 */
    private String remark;
    /** 创建时间 */
    private LocalDateTime createTime;
}
