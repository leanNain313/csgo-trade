package com.csgo.trading.client.probe;

import com.csgo.trading.client.csqaq.CsqaqApiClient;
import com.csgo.trading.config.properties.ThirdPartyApiProperties;
import com.csgo.trading.service.system.ThirdPartyApiStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 官方 CSQAQ 探活。同一类型下的每个接口按 YAML 地址单独请求，不写业务表，也不进入官方限流队列。
 */
@Component
@RequiredArgsConstructor
public class CsqaqOfficialProbeStrategy extends AbstractThirdPartyProbeStrategy {

    private final CsqaqApiClient csqaqApiClient;
    private final ThirdPartyApiStatusService statusService;

    @Override
    public boolean supports(ThirdPartyApiProperties.Probe probe) {
        return probe != null
                && ThirdPartyApiProperties.TYPE_CSQAQ.equals(probe.getType())
                && ThirdPartyApiProperties.MODE_DIRECT.equalsIgnoreCase(probe.getMode());
    }

    @Override
    public ProbeOutcome execute(ThirdPartyApiProperties.Probe probe) {
        String url = probe.targetUrl();
        long start = System.currentTimeMillis();
        try {
            csqaqApiClient.probe(url, probe.httpMethod(), probe.getBody());
            statusService.mark(probe.getCode(), probe.getName(), url, true,
                    System.currentTimeMillis() - start, "探活成功");
            return ProbeOutcome.up("UP");
        } catch (RuntimeException e) {
            statusService.mark(probe.getCode(), probe.getName(), url, false,
                    System.currentTimeMillis() - start, e.getMessage());
            return ProbeOutcome.down(e.getMessage());
        }
    }
}
