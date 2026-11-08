package com.csgo.trading.vo.member;

import lombok.Data;

/**
 * 会员各项额度的当前用量，用于会员中心展示进度。
 * <p>
 * 上限字段来自 {@code member_plan}，{@code -1} 表示不限制，前端应显示为「不限」。
 * </p>
 */
@Data
public class MemberUsageVO {
    /** 已使用监控分组数 */
    private Long monitorGroupUsed;
    /** 监控分组上限 */
    private Integer monitorGroupLimit;
    /** 已监控饰品总数 */
    private Long monitorItemUsed;
    /** 监控饰品上限 */
    private Integer monitorItemLimit;
    /** 开放接口是否可用（1/0） */
    private Integer openApiEnabled;
    /** 已创建令牌数 */
    private Long openApiTokenUsed;
    /** 可创建令牌上限 */
    private Integer openApiTokenLimit;
    /** 本月 AI 已用次数 */
    private Integer aiUsed;
    /** AI 每月上限 */
    private Integer aiMonthlyLimit;
}
