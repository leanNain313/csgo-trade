package com.csgo.trading.client.probe;

import com.csgo.trading.client.csqaqcrawl.CsqaqCrawlApiQueueProducer;
import com.csgo.trading.config.properties.ThirdPartyApiProperties;
import com.csgo.trading.enums.CsqaqCrawlStrategyEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 爬取服务探活。每个接口单独入队，由消费者按 2 秒限流请求对应路由。
 */
@Component
@RequiredArgsConstructor
public class CsqaqCrawlProbeStrategy extends AbstractThirdPartyProbeStrategy {

    private final CsqaqCrawlApiQueueProducer crawlApiQueueProducer;

    @Override
    public boolean supports(ThirdPartyApiProperties.Probe probe) {
        return probe != null
                && ThirdPartyApiProperties.TYPE_CSQAQ_CRAWL.equals(probe.getType())
                && probe.crawlQueue();
    }

    @Override
    public ProbeOutcome execute(ThirdPartyApiProperties.Probe probe) {
        Map<String, Object> params = new HashMap<>();
        params.put(ThirdPartyApiProperties.PARAM_CODE, probe.getCode());
        boolean queued = crawlApiQueueProducer.enqueue(CsqaqCrawlStrategyEnum.CRAWL_HEALTH, params, false);
        if (!queued) {
            return ProbeOutcome.down("爬取服务探活未入队");
        }
        return ProbeOutcome.queued("已入队");
    }
}
