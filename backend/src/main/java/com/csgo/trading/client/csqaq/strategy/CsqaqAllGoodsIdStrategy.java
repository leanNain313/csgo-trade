package com.csgo.trading.client.csqaq.strategy;

import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.client.csqaq.AbstractCsqaqApiStrategy;
import com.csgo.trading.client.csqaq.CsqaqApiClient;
import com.csgo.trading.enums.CsqaqApiStrategyEnum;
import com.csgo.trading.util.LogPayloadUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * CSQAQ 全量 goodsId 调用策略（调试/管理）；结果写入 Redis。
 */
@Slf4j
@Component(CsqaqApiStrategyEnum.BeanNames.ALL_GOODS_ID)
@RequiredArgsConstructor
public class CsqaqAllGoodsIdStrategy extends AbstractCsqaqApiStrategy {

    private final CsqaqApiClient csqaqApiClient;
    private final RedisCacheService cacheService;

    @Override
    public CsqaqApiStrategyEnum supportType() {
        return CsqaqApiStrategyEnum.ALL_GOODS_ID;
    }

    @Override
    public void execute(Map<String, Object> params) {
        log.info("CSQAQ 策略开始全量 goodsId params={}", LogPayloadUtil.toLogJson(params));
        Map<String, Object> result = csqaqApiClient.fetchAllGoodsId();
        cacheService.set(CacheKeys.CSQAQ_ALL_GOODS_ID_LAST, result, 1, TimeUnit.DAYS);
        log.info("CSQAQ 策略全量 goodsId 完成 result={}", LogPayloadUtil.toLogJson(result));
    }
}
