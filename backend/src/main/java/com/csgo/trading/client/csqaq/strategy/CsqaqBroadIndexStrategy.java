package com.csgo.trading.client.csqaq.strategy;

import com.csgo.trading.client.csqaq.AbstractCsqaqApiStrategy;
import com.csgo.trading.enums.CsqaqApiStrategyEnum;
import com.csgo.trading.service.market.BroadMarketService;
import com.csgo.trading.util.LogPayloadUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 队列中的指数任务改为同步 SteamDT 开放平台最新指数。
 */
@Slf4j
@Component(CsqaqApiStrategyEnum.BeanNames.BROAD_INDEX)
@RequiredArgsConstructor
public class CsqaqBroadIndexStrategy extends AbstractCsqaqApiStrategy {

    private final BroadMarketService broadMarketService;

    @Override
    public CsqaqApiStrategyEnum supportType() {
        return CsqaqApiStrategyEnum.BROAD_INDEX;
    }

    @Override
    public void execute(Map<String, Object> params) {
        log.info("指数策略开始同步 SteamDT 最新指数 params={}", LogPayloadUtil.toLogJson(params));
        broadMarketService.executeSyncIndexQuote();
        log.info("SteamDT 最新指数同步完成");
    }
}
