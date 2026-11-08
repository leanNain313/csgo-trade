package com.csgo.trading.service.market;

import com.csgo.trading.vo.trade.InventoryGroupVO;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * CSGO 饰品市价与库存估值服务接口。
 * 库存市价与饰品监控共用 Redis 缓存：按 goodId 读取，10 分钟内直接拼接，过期后再向 CSQAQ 回源。
 */
public interface MarketPriceService {
    /**
     * 刷新指定用户当前库存中所有饰品的悠悠有品市价，并写入与饰品监控共用的 10 分钟缓存。
     * 同一用户 5 秒内只能触发一次。按 goodId 去重批量询价，最多顺带补全 5 个饰品的图片 URL。
     * 响应直接返回带 currentPrice 的 groups，避免前端刷新后再查一次仍拿不到市价。
     * @param userId 用户唯一标识
     * @return 含 refreshedCount、priceUpdatedAt 与 groups（库存分组列表，已拼市价）的 Map
     * @throws RuntimeException 刷新过于频繁、正在刷新或第三方价格全部失败时抛出面向用户的提示
     */
    Map<String, Object> refreshInventoryPrices(Long userId);

    /**
     * 获取该用户最近一次手动刷新库存市价的时间。
     * 从 Redis 键 price:refresh:{userId} 读取，有效期 10 分钟。库存列表上的价格时间来自共用缓存，不依赖本方法。
     * @param userId 用户唯一标识
     * @return 上次手动刷新时间；从未刷新或缓存已过期时返回 null
     */
    LocalDateTime getLastRefreshTime(Long userId);

    /**
     * 按饰品维度分组展示用户当前未售出库存，并附带市价、浮盈与分类筛选。
     * 同一 goodId（或名称）+ 磨损等级为一组。市价从饰品监控共用缓存按 goodId 拼接，缓存没有或超过 10 分钟时回源后再拼。
     * @param userId 用户唯一标识
     * @param itemName 饰品中文名包含匹配，为空则不过滤
     * @param categoryIds 逗号分隔的分类 ID，命中自身或下级，多个为或；为空则不按分类过滤
     * @param uncategorized 为 true 时包含没有任何分类关联的饰品
     * @return 库存分组视图列表，每组含饰品信息、数量、市价、浮盈及全部分类
     */
    List<InventoryGroupVO> getGroupedInventory(Long userId, String itemName, String categoryIds, Boolean uncategorized);
}
