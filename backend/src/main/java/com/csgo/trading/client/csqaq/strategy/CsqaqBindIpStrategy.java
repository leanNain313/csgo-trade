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
 * CSQAQ 白名单 IP 绑定策略；结果写入 Redis 供管理端查看。
 */
@Slf4j
@Component(CsqaqApiStrategyEnum.BeanNames.BIND_IP)
@RequiredArgsConstructor
public class CsqaqBindIpStrategy extends AbstractCsqaqApiStrategy {

    private final CsqaqApiClient csqaqApiClient;
    private final RedisCacheService cacheService;

    @Override
    public CsqaqApiStrategyEnum supportType() {
        return CsqaqApiStrategyEnum.BIND_IP;
    }

    @Override
    public void execute(Map<String, Object> params) {
        log.info("CSQAQ 策略开始绑定 IP params={}", LogPayloadUtil.toLogJson(params));
        Map<String, Object> result = csqaqApiClient.bindLocalIp();
        cacheService.set(CacheKeys.CSQAQ_BIND_IP_LAST, result, 7, TimeUnit.DAYS);
        log.info("CSQAQ 策略 IP 绑定完成 result={}", LogPayloadUtil.toLogJson(result));
    }
}
