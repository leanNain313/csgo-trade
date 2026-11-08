package com.csgo.trading.client.csqaq.strategy;

import cn.hutool.core.util.StrUtil;
import com.csgo.trading.client.csqaq.AbstractCsqaqApiStrategy;
import com.csgo.trading.client.csqaq.CsqaqTaskParams;
import com.csgo.trading.enums.CsqaqApiStrategyEnum;
import com.csgo.trading.service.market.BroadMarketService;
import com.csgo.trading.util.LogPayloadUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * CSQAQ 大盘 K 线同步策略。
 */
@Slf4j
@Component(CsqaqApiStrategyEnum.BeanNames.BROAD_KLINE)
@RequiredArgsConstructor
public class CsqaqBroadKlineStrategy extends AbstractCsqaqApiStrategy {

    private final BroadMarketService broadMarketService;

    @Override
    public CsqaqApiStrategyEnum supportType() {
        return CsqaqApiStrategyEnum.BROAD_KLINE;
    }

    @Override
    public void execute(Map<String, Object> params) {
        String period = params == null ? null : String.valueOf(params.getOrDefault(CsqaqTaskParams.PERIOD, ""));
        if (StrUtil.isBlank(period) || "null".equals(period)) {
            throw new IllegalArgumentException("BROAD_KLINE 缺少 period");
        }
        boolean fullSync = false;
        if (params.get(CsqaqTaskParams.FULL_SYNC) != null) {
            Object raw = params.get(CsqaqTaskParams.FULL_SYNC);
            if (raw instanceof Boolean b) {
                fullSync = b;
            } else {
                fullSync = Boolean.parseBoolean(String.valueOf(raw));
            }
        }
        log.info("CSQAQ 策略开始同步 K 线 period={} fullSync={} params={}",
                period, fullSync, LogPayloadUtil.toLogJson(params));
        broadMarketService.executeSyncKline(period, fullSync);
        log.info("CSQAQ 策略 K 线同步完成 period={} fullSync={}", period, fullSync);
    }
}
