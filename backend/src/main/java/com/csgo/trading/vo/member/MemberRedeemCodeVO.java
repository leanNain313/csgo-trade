package com.csgo.trading.vo.member;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会员兑换码视图。
 */
@Data
public class MemberRedeemCodeVO {
    /** 主键 */
    private Long id;
    /** 兑换码 */
    private String code;
    /** 兑换后等级 */
    private String level;
    /** 兑换时长（天） */
    private Integer durationDays;
    /** UNUSED / USED / DISABLED */
    private String status;
    /** 兑换码本身有效期 */
    private LocalDateTime expireTime;
    /** 使用人用户 ID */
    private Long usedByUserId;
    /** 使用人用户名 */
    private String usedByUsername;
    /** 使用时间 */
    private LocalDateTime usedTime;
    /** 批次号 */
    private String batchNo;
    /** 备注 */
    private String remark;
    /** 创建时间 */
    private LocalDateTime createTime;
}
