package com.csgo.trading.client.csqaqcrawl.strategy;

import com.csgo.trading.client.csqaqcrawl.AbstractCsqaqCrawlStrategy;
import com.csgo.trading.client.csqaqcrawl.CsqaqCrawlApiClient;
import com.csgo.trading.client.csqaqcrawl.CsqaqCrawlCallResult;
import com.csgo.trading.enums.CsqaqCrawlStrategyEnum;
import com.csgo.trading.service.market.impl.ItemKlineServiceImpl;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 饰品 K 线差量。时 K 只拉最近窗口；4 小时、日 K、周 K 按原窗口用已入库时 K 计算。
 */
@Component(CsqaqCrawlStrategyEnum.BeanNames.KLINE_DELTA)
public class CsqaqCrawlKlineDeltaStrategy extends AbstractCsqaqCrawlStrategy {

    private final CsqaqCrawlApiClient crawlApiClient;
    private final ItemKlineServiceImpl itemKlineService;

    public CsqaqCrawlKlineDeltaStrategy(CsqaqCrawlApiClient crawlApiClient,
                                         @Lazy ItemKlineServiceImpl itemKlineService) {
        this.crawlApiClient = crawlApiClient;
        this.itemKlineService = itemKlineService;
    }

    @Override
    public CsqaqCrawlStrategyEnum supportType() {
        return CsqaqCrawlStrategyEnum.KLINE_DELTA;
    }

    @Override
    public void execute(Map<String, Object> params) {
        Integer goodId = CsqaqCrawlKlineParams.goodId(params);
        String period = CsqaqCrawlKlineParams.period(params);
        if (!ItemKlineServiceImpl.HOUR_PERIOD.equals(period)) {
            itemKlineService.rebuildFromHours(goodId, period, false);
            return;
        }
        CsqaqCrawlCallResult result = crawlApiClient.fetchKlineDelta(goodId, 2, period);
        if (result.getCode() != 200) {
            throw new IllegalStateException(result.getMessage());
        }
        itemKlineService.savePoints(goodId, period, result.getPoints());
    }
}
