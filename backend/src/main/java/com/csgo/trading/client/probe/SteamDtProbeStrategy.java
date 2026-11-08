package com.csgo.trading.client.probe;

import com.csgo.trading.client.steamdt.SteamDtOpenClient;
import com.csgo.trading.client.steamdt.SteamDtWebClient;
import com.csgo.trading.config.properties.ThirdPartyApiProperties;
import com.csgo.trading.service.system.ThirdPartyApiStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * SteamDT 探活。网页统计走网页客户端，开放平台大盘指数走开放平台客户端。
 */
@Component
@RequiredArgsConstructor
public class SteamDtProbeStrategy extends AbstractThirdPartyProbeStrategy {

    private final SteamDtWebClient steamDtWebClient;
    private final SteamDtOpenClient steamDtOpenClient;
    private final ThirdPartyApiStatusService statusService;

    @Override
    public boolean supports(ThirdPartyApiProperties.Probe probe) {
        return probe != null
                && ThirdPartyApiProperties.TYPE_STEAMDT.equals(probe.getType())
                && ThirdPartyApiProperties.MODE_DIRECT.equalsIgnoreCase(probe.getMode());
    }

    @Override
    public ProbeOutcome execute(ThirdPartyApiProperties.Probe probe) {
        String url = probe.targetUrl();
        long start = System.currentTimeMillis();
        try {
            if (isOpenIndex(probe)) {
                steamDtOpenClient.probe(url);
            } else {
                steamDtWebClient.probe(url);
            }
            statusService.mark(probe.getCode(), probe.getName(), url, true,
                    System.currentTimeMillis() - start, "探活成功");
            return ProbeOutcome.up("UP");
        } catch (RuntimeException e) {
            statusService.mark(probe.getCode(), probe.getName(), url, false,
                    System.currentTimeMillis() - start, e.getMessage());
            return ProbeOutcome.down(e.getMessage());
        }
    }

    /**
     * 开放平台指数与网页统计的响应格式不同，按路径分开探活。
     */
    private boolean isOpenIndex(ThirdPartyApiProperties.Probe probe) {
        String path = probe.getPath();
        return path != null && path.contains("/open/cs2/broad/v1/index");
    }
}
