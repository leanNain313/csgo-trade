package com.csgo.trading.service.item.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.client.csqaq.CsqaqApiQueueProducer;
import com.csgo.trading.client.csqaq.CsqaqTaskParams;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.enums.CsqaqApiStrategyEnum;
import com.csgo.trading.mapper.item.MarketItemMapper;
import com.csgo.trading.service.item.MarketItemImageService;
import com.csgo.trading.vo.item.MarketItemVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * CSGO 饰品图片 URL 补全实现：缺失时异步入队 CSQAQ 拉取，立即返回现有值。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MarketItemImageServiceImpl implements MarketItemImageService {

    private static final int MAX_ENQUEUE_PER_BATCH = 5;

    private final MarketItemMapper marketItemMapper;
    private final CsqaqApiQueueProducer csqaqApiQueueProducer;
    private final RedisCacheService cacheService;

    /**
     * 已有 imageUrl 直接返回；否则在未 miss 时入队后返回 null。
     */
    @Override
    public String ensureImageUrl(MarketItem item) {
        if (item == null) {
            return null;
        }
        if (hasImage(item.getImageUrl())) {
            return item.getImageUrl();
        }
        if (item.getGoodId() == null || isMissCached(item.getGoodId())) {
            return null;
        }
        csqaqApiQueueProducer.enqueue(CsqaqApiStrategyEnum.GOOD_IMAGE,
                Map.of(CsqaqTaskParams.GOOD_ID, item.getGoodId()));
        return null;
    }

    /**
     * 按 goodId 查库后调用 ensureImageUrl。
     */
    @Override
    public String ensureImageUrlByGoodId(Integer goodId) {
        if (goodId == null) {
            return null;
        }
        MarketItem item = marketItemMapper.selectOne(
                new LambdaQueryWrapper<MarketItem>().eq(MarketItem::getGoodId, goodId));
        if (item == null) {
            return null;
        }
        return ensureImageUrl(item);
    }

    /**
     * 为列表中缺失图片的 VO 入队补全，单批最多 5 个。
     */
    @Override
    public void enrichImages(List<MarketItemVO> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        int queued = 0;
        for (MarketItemVO vo : items) {
            if (queued >= MAX_ENQUEUE_PER_BATCH) {
                break;
            }
            if (hasImage(vo.getImageUrl()) || vo.getGoodId() == null || isMissCached(vo.getGoodId())) {
                continue;
            }
            csqaqApiQueueProducer.enqueue(CsqaqApiStrategyEnum.GOOD_IMAGE,
                    Map.of(CsqaqTaskParams.GOOD_ID, vo.getGoodId()));
            queued++;
        }
    }

    private boolean isMissCached(Integer goodId) {
        return goodId != null && cacheService.exists(CacheKeys.marketImageMiss(goodId));
    }

    private boolean hasImage(String url) {
        return url != null && !url.isBlank();
    }
}
