package com.csgo.trading.service.member;

/**
 * AI 使用次数服务（预留）。
 * <p>
 * 本期只提供计数能力，供后续 AI 功能接入时调用 {@link #consume} 扣减额度，
 * 暂不在任何业务流程中强制校验。额度上限由会员档位的 {@code ai_monthly_limit} 决定。
 * </p>
 */
public interface MemberAiQuotaService {
    /**
     * 本月已使用次数。
     * @param userId 用户 ID
     * @return 已使用次数
     */
    int usedThisMonth(Long userId);

    /**
     * 本月剩余次数。
     * @param userId 用户 ID
     * @param monthlyLimit 会员档位的每月上限，-1 表示不限
     * @return 剩余次数，不限制时返回 -1
     */
    int remainingThisMonth(Long userId, int monthlyLimit);

    /**
     * 记录一次 AI 使用（预留接口，暂未被业务调用）。
     * @param userId 用户 ID
     * @param delta 本次使用次数
     * @return 记录后的已用次数
     */
    int consume(Long userId, int delta);
}
