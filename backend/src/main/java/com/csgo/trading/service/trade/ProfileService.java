package com.csgo.trading.service.trade;

import com.csgo.trading.dto.trade.PrincipalAdjustDTO;
import com.csgo.trading.vo.trade.ProfileOverviewVO;

/**
 * 个人中心：本金、剩余本金、目前总金额，以及库存饰品相对上一轮采样的涨跌。
 * <p>
 * 数据按当前登录用户隔离。涨跌采样由定时任务调用，默认每小时一轮，实际间隔以任务配置的 Cron 为准。
 * </p>
 */
public interface ProfileService {
    /**
     * 查询当前用户的个人中心总览。
     * 本金来自账户表。剩余本金扣除卖出净亏损和在库购入价，目前总金额再加上实时库存市值。
     * @return 本金、剩余本金、目前总金额、涨跌消息和最近流水
     * @throws RuntimeException 未登录时抛出
     */
    ProfileOverviewVO getOverview();

    /**
     * 增加或减少当前用户的本金，并记一条流水。
     * 金额必须为正。减少后的本金小于 0 时拒绝。成功后返回最新总览。
     * @param dto 方向、金额和可选备注
     * @return 调整后的个人中心总览
     * @throws RuntimeException 未登录、金额不合法或减少后本金为负时抛出
     */
    ProfileOverviewVO adjustPrincipal(PrincipalAdjustDTO dto);

    /**
     * 为所有有库存的用户采样在库饰品单价，并与上一轮快照比较涨跌。
     * 周期读取任务 {@code inventoryPriceChange} 当前的 Cron，读不到时按 60 分钟。
     * 同一 goodId 一轮只记一条。没有市价的饰品跳过。超过 14 天的快照会删掉。
     * @return 给任务中心看的执行摘要
     */
    String sampleInventoryPriceChanges();
}
