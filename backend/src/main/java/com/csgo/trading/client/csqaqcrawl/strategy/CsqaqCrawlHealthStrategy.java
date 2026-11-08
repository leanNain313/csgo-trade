package com.csgo.trading.client.csqaqcrawl.strategy;

import cn.hutool.core.util.StrUtil;
import com.csgo.trading.client.csqaqcrawl.AbstractCsqaqCrawlStrategy;
import com.csgo.trading.client.csqaqcrawl.CsqaqCrawlApiClient;
import com.csgo.trading.config.properties.ThirdPartyApiProperties;
import com.csgo.trading.enums.CsqaqCrawlStrategyEnum;
import com.csgo.trading.service.system.ThirdPartyApiStatusService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 爬取服务探活。按入队参数中的接口编码请求对应路由，并把结果写回该接口的监控状态。
 */
@Slf4j
@Component(CsqaqCrawlStrategyEnum.BeanNames.CRAWL_HEALTH)
@RequiredArgsConstructor
public class CsqaqCrawlHealthStrategy extends AbstractCsqaqCrawlStrategy {

    private final CsqaqCrawlApiClient csqaqCrawlApiClient;
    private final ThirdPartyApiProperties thirdPartyApiProperties;
    private final ThirdPartyApiStatusService statusService;

    @Override
    public CsqaqCrawlStrategyEnum supportType() {
        return CsqaqCrawlStrategyEnum.CRAWL_HEALTH;
    }

    /**
     * 按参数中的接口编码请求 YAML 配置的地址。失败时先写 DOWN，再抛出，让队列任务记为失败。
     * @param params 至少包含 code
     */
    @Override
    public void execute(Map<String, Object> params) {
        Object rawCode = params == null ? null : params.get(ThirdPartyApiProperties.PARAM_CODE);
        String code = rawCode == null ? "" : String.valueOf(rawCode);
        ThirdPartyApiProperties.Probe probe = thirdPartyApiProperties.find(code);
        if (probe == null || StrUtil.isBlank(code)) {
            throw new IllegalArgumentException("爬取服务探活缺少接口编码");
        }
        String url = probe.targetUrl();
        long start = System.currentTimeMillis();
        try {
            csqaqCrawlApiClient.probe(url);
            statusService.mark(probe.getCode(), probe.getName(), url, true,
                    System.currentTimeMillis() - start, "探活成功");
            log.info("爬取服务探活通过 code={} url={}", probe.getCode(), url);
        } catch (RuntimeException e) {
            statusService.mark(probe.getCode(), probe.getName(), url, false,
                    System.currentTimeMillis() - start, e.getMessage());
            throw e;
        }
    }
}
