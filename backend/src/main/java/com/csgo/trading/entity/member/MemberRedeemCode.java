package com.csgo.trading.entity.member;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会员兑换码，对应表 {@code member_redeem_code}。
 * <p>
 * 管理员可自定义等级与时长批量生成。核销后状态置为 USED 并记录使用人与时间，
 * 同一兑换码只能使用一次（核销时对行加锁防并发）。
 * </p>
 */
@Data
@TableName("member_redeem_code")
public class MemberRedeemCode {
    /** 未使用 */
    public static final String UNUSED = "UNUSED";
    /** 已使用 */
    public static final String USED = "USED";
    /** 已停用 */
    public static final String DISABLED = "DISABLED";

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 兑换码 */
    private String code;
    /** 兑换后等级 */
    private String level;
    /** 兑换时长（天） */
    private Integer durationDays;
    /** {@link #UNUSED} / {@link #USED} / {@link #DISABLED} */
    private String status;
    /** 兑换码本身有效期，NULL 表示永久有效 */
    private LocalDateTime expireTime;
    /** 使用人用户 ID */
    private Long usedByUserId;
    /** 使用时间 */
    private LocalDateTime usedTime;
    /** 批次号 */
    private String batchNo;
    /** 备注 */
    private String remark;
    /** 创建管理员 ID */
    private Long createBy;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
