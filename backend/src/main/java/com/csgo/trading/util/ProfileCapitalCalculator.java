package com.csgo.trading.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 个人中心本金公式。
 * <p>
 * 剩余本金 = 原始本金 - 卖出净亏损 - 在库饰品购入价。
 * 卖出净亏损 = 亏损单金额 - 盈利单金额；盈利大于亏损时按 0，不再把亏损单单独扣掉。
 * 目前总金额 = 剩余本金 + 实时库存市值。库存浮亏浮盈体现在市值里，不从剩余本金里再扣一次。
 * 金额统一保留两位小数，空值按 0 处理。
 * </p>
 */
public final class ProfileCapitalCalculator {
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private ProfileCapitalCalculator() {
    }

    /**
     * 本金计算结果，金额单位都是元。
     * @param principal 原始本金
     * @param loss 卖出净亏损，亏损单减去盈利单，不小于 0
     * @param inventoryCost 在库购入价
     * @param inventoryMarketValue 实时库存市值
     * @param remainingPrincipal 剩余本金
     * @param totalAmount 目前总金额
     */
    public record Figures(
            BigDecimal principal,
            BigDecimal loss,
            BigDecimal inventoryCost,
            BigDecimal inventoryMarketValue,
            BigDecimal remainingPrincipal,
            BigDecimal totalAmount
    ) {
    }

    /**
     * 按个人中心公式计算剩余本金和目前总金额。
     * 剩余本金 = 本金 - 卖出净亏损 - 在库购入价。目前总金额 = 剩余本金 + 实时库存市值。
     * @param principal 原始本金，空按 0
     * @param realizedLoss 卖出亏损单合计，空按 0
     * @param realizedProfit 卖出盈利单合计，空按 0
     * @param inventoryCost 在库购入价，空按 0
     * @param inventoryMarketValue 实时库存市值，空按 0
     * @return 两位小数的本金、净亏损、购入价、库存市值、剩余本金和目前总金额
     */
    public static Figures calculate(BigDecimal principal, BigDecimal realizedLoss, BigDecimal realizedProfit,
                                    BigDecimal inventoryCost, BigDecimal inventoryMarketValue) {
        BigDecimal base = money(principal);
        BigDecimal loss = money(realizedLoss).subtract(money(realizedProfit));
        if (loss.signum() < 0) {
            loss = ZERO;
        }
        BigDecimal cost = money(inventoryCost);
        BigDecimal market = money(inventoryMarketValue);
        BigDecimal remaining = base.subtract(loss).subtract(cost);
        BigDecimal total = remaining.add(market);
        return new Figures(base, loss, cost, market, money(remaining), money(total));
    }

    /**
     * 把金额规范成两位小数，空值当 0。
     * @param value 原始金额
     * @return 不为空的两位小数
     */
    public static BigDecimal money(BigDecimal value) {
        if (value == null) {
            return ZERO;
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
