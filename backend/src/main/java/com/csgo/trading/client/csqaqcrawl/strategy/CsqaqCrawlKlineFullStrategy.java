package com.csgo.trading.client.csqaqcrawl.strategy;

import com.csgo.trading.client.csqaqcrawl.AbstractCsqaqCrawlStrategy;
import com.csgo.trading.client.csqaqcrawl.CsqaqCrawlApiClient;
import com.csgo.trading.client.csqaqcrawl.CsqaqCrawlCallResult;
import com.csgo.trading.enums.CsqaqCrawlStrategyEnum;
import com.csgo.trading.service.market.impl.ItemKlineServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 饰品 K 线全量。时 K 调用爬取服务；4 小时、日 K、周 K 用已入库时 K 计算。
 */
@Component(CsqaqCrawlStrategyEnum.BeanNames.KLINE_FULL)
public class CsqaqCrawlKlineFullStrategy extends AbstractCsqaqCrawlStrategy {

    private final CsqaqCrawlApiClient crawlApiClient;
    private final ItemKlineServiceImpl itemKlineService;

    public CsqaqCrawlKlineFullStrategy(CsqaqCrawlApiClient crawlApiClient,
                                        @Lazy ItemKlineServiceImpl itemKlineService) {
        this.crawlApiClient = crawlApiClient;
        this.itemKlineService = itemKlineService;
    }

    @Override
    public CsqaqCrawlStrategyEnum supportType() {
        return CsqaqCrawlStrategyEnum.KLINE_FULL;
    }

    @Override
    public void execute(Map<String, Object> params) {
        Integer goodId = CsqaqCrawlKlineParams.goodId(params);
        String period = CsqaqCrawlKlineParams.period(params);
        if (!ItemKlineServiceImpl.HOUR_PERIOD.equals(period)) {
            itemKlineService.rebuildFromHours(goodId, period, true);
            return;
        }
        CsqaqCrawlCallResult result = crawlApiClient.fetchKline(goodId, 2, period, null, null, null, true);
        if (result.getCode() != 200) {
            throw new IllegalStateException(result.getMessage());
        }
        itemKlineService.savePoints(goodId, period, result.getPoints());
    }
}
