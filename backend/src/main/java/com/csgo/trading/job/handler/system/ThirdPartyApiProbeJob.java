package com.csgo.trading.job.handler.system;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.system.ThirdPartyApiService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 第三方接口探活。探查 CSQAQ、SteamDT 与爬取服务是否可用。
 * 代码就绪后在定时任务页登记一次才会按 Cron 执行。
 */
@Component
@RequiredArgsConstructor
public class ThirdPartyApiProbeJob implements ScheduledJob {
    private final ThirdPartyApiService thirdPartyApiService;

    @Override
    public String code() {
        return "thirdPartyApiProbe";
    }

    @Override
    public String name() {
        return "第三方接口探活";
    }

    @Override
    public String description() {
        return "每小时探查 CSQAQ、SteamDT 与爬取服务是否可用";
    }

    @Override
    public String defaultCron() {
        return "0 0 * * * ?";
    }

    @Override
    public String execute() {
        return thirdPartyApiService.probeScheduled();
    }
}
