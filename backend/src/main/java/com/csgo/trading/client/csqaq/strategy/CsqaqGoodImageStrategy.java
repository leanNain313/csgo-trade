package com.csgo.trading.client.csqaq.strategy;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.client.csqaq.AbstractCsqaqApiStrategy;
import com.csgo.trading.client.csqaq.CsqaqApiClient;
import com.csgo.trading.client.csqaq.CsqaqTaskParams;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.entity.monitor.ItemMonitor;
import com.csgo.trading.enums.CsqaqApiStrategyEnum;
import com.csgo.trading.mapper.item.MarketItemMapper;
import com.csgo.trading.mapper.monitor.ItemMonitorMapper;
import com.csgo.trading.util.LogPayloadUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * CSQAQ 饰品图片拉取策略：调用详情接口并回写 market_item 与 item_monitor 的 image_url。
 */
@Slf4j
@Component(CsqaqApiStrategyEnum.BeanNames.GOOD_IMAGE)
@RequiredArgsConstructor
public class CsqaqGoodImageStrategy extends AbstractCsqaqApiStrategy {

    private static final long MISS_CACHE_MINUTES = 30;

    private final CsqaqApiClient csqaqApiClient;
    private final MarketItemMapper marketItemMapper;
    private final ItemMonitorMapper itemMonitorMapper;
    private final RedisCacheService cacheService;

    @Override
    public CsqaqApiStrategyEnum supportType() {
        return CsqaqApiStrategyEnum.GOOD_IMAGE;
    }

    @Override
    public void execute(Map<String, Object> params) {
        Integer goodId = toInteger(params == null ? null : params.get(CsqaqTaskParams.GOOD_ID));
        if (goodId == null) {
            log.info("CSQAQ 策略补图跳过：goodId 为空 params={}", LogPayloadUtil.toLogJson(params));
            return;
        }
        MarketItem item = marketItemMapper.selectOne(
                new LambdaQueryWrapper<MarketItem>().eq(MarketItem::getGoodId, goodId));
        if (item == null) {
            log.info("CSQAQ 策略补图跳过：目录不存在 goodId={}", goodId);
            return;
        }
        if (StrUtil.isNotBlank(item.getImageUrl())) {
            syncMonitorImage(goodId, item.getImageUrl());
            log.info("CSQAQ 策略补图跳过：已有图片 goodId={} imageUrl={}", goodId, item.getImageUrl());
            return;
        }
        String imageUrl = csqaqApiClient.fetchGoodImage(goodId);
        if (StrUtil.isBlank(imageUrl)) {
            cacheService.set(CacheKeys.marketImageMiss(goodId), "1", MISS_CACHE_MINUTES, TimeUnit.MINUTES);
            log.info("CSQAQ 策略补图结果为空已标记 miss goodId={}", goodId);
            return;
        }
        item.setImageUrl(imageUrl);
        marketItemMapper.updateById(item);
        syncMonitorImage(goodId, imageUrl);
        cacheService.evictMarketGood(goodId);
        log.info("CSQAQ 策略补图成功 goodId={} imageUrl={}", goodId, imageUrl);
    }

    /**
     * 同一 goodId 的监控记录同步这张图片，避免只更新了饰品目录。
     * @param goodId 饰品 good_id
     * @param imageUrl 图片地址
     */
    private void syncMonitorImage(Integer goodId, String imageUrl) {
        if (goodId == null || StrUtil.isBlank(imageUrl)) {
            return;
        }
        itemMonitorMapper.update(null, new LambdaUpdateWrapper<ItemMonitor>()
                .eq(ItemMonitor::getGoodId, goodId)
                .set(ItemMonitor::getImageUrl, imageUrl)
                .set(ItemMonitor::getUpdateTime, LocalDateTime.now()));
    }

    private Integer toInteger(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(raw));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
