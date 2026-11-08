package com.csgo.trading.vo.member;

import lombok.Data;

/**
 * 兑换码核销结果。
 */
@Data
public class MemberRedeemResultVO {
    /** 兑换等级 */
    private String level;
    /** 等级名称 */
    private String levelName;
    /** 新增天数 */
    private Integer addedDays;
    /** 新的到期时间 */
    private String expireTime;
    /** 提示文案 */
    private String message;
}
