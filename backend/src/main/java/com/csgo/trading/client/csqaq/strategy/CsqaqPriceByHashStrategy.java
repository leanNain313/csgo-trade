package com.csgo.trading.client.csqaq.strategy;

import cn.hutool.core.collection.CollUtil;
import com.csgo.trading.client.csqaq.AbstractCsqaqApiStrategy;
import com.csgo.trading.client.csqaq.CsqaqApiClient;
import com.csgo.trading.client.csqaq.CsqaqRateLimiter;
import com.csgo.trading.client.csqaq.CsqaqTaskParams;
import com.csgo.trading.enums.CsqaqApiStrategyEnum;
import com.csgo.trading.util.LogPayloadUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * CSQAQ 按 marketHashName 批量查出售价。接口单次最多 50 个，超出后按 50 条拆开请求。
 */
@Slf4j
@Component(CsqaqApiStrategyEnum.BeanNames.PRICE_BY_HASH)
@RequiredArgsConstructor
public class CsqaqPriceByHashStrategy extends AbstractCsqaqApiStrategy {

    private static final int PRICE_BATCH_SIZE = 50;
    private static final long PRICE_TTL_MINUTES = 30;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final CsqaqApiClient csqaqApiClient;
    private final CsqaqRateLimiter csqaqRateLimiter;
    private final StringRedisTemplate redisTemplate;

    @Override
    public CsqaqApiStrategyEnum supportType() {
        return CsqaqApiStrategyEnum.PRICE_BY_HASH;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(Map<String, Object> params) {
        List<String> hashNames = toStringList(params == null ? null : params.get(CsqaqTaskParams.HASH_NAMES));
        if (CollUtil.isEmpty(hashNames)) {
            return;
        }
        Map<String, BigDecimal> prices = new LinkedHashMap<>();
        int batchCount = (hashNames.size() + PRICE_BATCH_SIZE - 1) / PRICE_BATCH_SIZE;
        for (int i = 0; i < hashNames.size(); i += PRICE_BATCH_SIZE) {
            if (i > 0) {
                csqaqRateLimiter.acquire();
            }
            List<String> batch = new ArrayList<>(hashNames.subList(i, Math.min(i + PRICE_BATCH_SIZE, hashNames.size())));
            log.info("CSQAQ 出售价分批查询 batch={}/{} size={}", i / PRICE_BATCH_SIZE + 1, batchCount, batch.size());
            prices.putAll(csqaqApiClient.fetchPricesByHashNames(batch));
        }
        for (Map.Entry<String, BigDecimal> e : prices.entrySet()) {
            redisTemplate.opsForValue().set(priceKey(e.getKey()), e.getValue().toPlainString(),
                    PRICE_TTL_MINUTES, TimeUnit.MINUTES);
        }
        Object userIdObj = params.get(CsqaqTaskParams.USER_ID);
        if (userIdObj != null && !prices.isEmpty()) {
            String userId = String.valueOf(userIdObj);
            redisTemplate.opsForValue().set(lastRefreshKey(userId),
                    LocalDateTime.now().format(FMT), PRICE_TTL_MINUTES, TimeUnit.MINUTES);
        }
        log.info("CSQAQ 策略价格回写完成 requestCount={} resultCount={} userId={} prices={}",
                hashNames.size(), prices.size(), userIdObj, LogPayloadUtil.toLogJson(prices));
    }

    private List<String> toStringList(Object raw) {
        if (raw == null) {
            return List.of();
        }
        if (raw instanceof List<?> list) {
            List<String> result = new ArrayList<>();
            for (Object item : list) {
                if (item != null && !String.valueOf(item).isBlank()) {
                    result.add(String.valueOf(item));
                }
            }
            return result;
        }
        return List.of(String.valueOf(raw));
    }

    private String priceKey(String hash) {
        return "price:yyyp:" + hash;
    }

    private String lastRefreshKey(String userId) {
        return "price:refresh:" + userId;
    }
}
