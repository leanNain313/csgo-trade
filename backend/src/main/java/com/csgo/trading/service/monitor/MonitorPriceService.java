package com.csgo.trading.service.monitor;

import com.csgo.trading.vo.monitor.ItemMonitorVO;
import com.csgo.trading.vo.monitor.MonitorPriceQuote;

import java.util.List;
import java.util.Map;

/**
 * 饰品监控与库存共用的市场价格缓存。
 * <p>
 * 价格放在 Redis Hash 中：大 key 为 {@code goodId % 10}，小 key 为 goodId，value 为悠悠有品售价和写入时间。
 * 饰品监控列表、库存分组列表都读这份缓存；未命中或超过 10 分钟时回源 CSQAQ 并回填。
 * 定时任务每两分钟刷新监控表里的全部饰品，避免监控页在缓存过期后整表回源。
 * </p>
 */
public interface MonitorPriceService {
    /**
     * 为监控列表填充当前市场价。
     * 先按 goodId 读取 10 分钟内的 Hash；没有缓存且有英文名时，调用第三方价格接口并写入同一缓存。
     * 接口失败时保留已读到的缓存价，不让列表整体失败。
     * @param items 当前分组的监控视图，方法内写入 {@code currentPrice}
     */
    void attachPrices(List<ItemMonitorVO> items);

    /**
     * 按 goodId 读取共用市价缓存，并把价格拼给调用方。
     * 库存分组查询使用本方法：先读缓存，未命中或超过 10 分钟的饰品再按英文名回源并回填。
     * 没有英文名的未命中项不会请求第三方。第三方失败时返回已经命中的缓存，不抛给列表接口。
     * @param hashByGoodId key 为 goodId，value 为 marketHashName；空映射直接返回空结果
     * @return 当前仍有效的报价，key 为 goodId
     */
    Map<Integer, MonitorPriceQuote> loadQuotes(Map<Integer, String> hashByGoodId);

    /**
     * 忽略未过期缓存，按英文名重新查询并写入共用的 10 分钟缓存。
     * 用于库存页手动刷新。一个批次都没成功且存在失败批次时抛出面向用户的异常。
     * @param hashByGoodId key 为 goodId，value 为 marketHashName
     * @return 本次写入的报价，key 为 goodId
     * @throws RuntimeException 需要刷新的饰品全部失败时抛出
     */
    Map<Integer, MonitorPriceQuote> refreshQuotes(Map<Integer, String> hashByGoodId);

    /**
     * 刷新监控表中全部饰品的市场价格缓存。
     * 按 marketHashName 每批最多 50 个请求第三方，结果按 goodId 写入对应 Hash 分片，有效期 10 分钟。
     * @return 面向任务中心的执行摘要
     * @throws RuntimeException 一个价格都没刷新到且存在失败批次
     */
    String refreshMaintainedPrices();
}
