package com.csgo.trading.job.handler.market;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.market.BroadMarketService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 大盘差量采集。差量采集 SteamDT 成交额快照、SteamDT 大盘 K 线与 CSQAQ 大盘 K 线。
 * 代码就绪后在定时任务页登记一次才会按 Cron 执行。
 */
@Component
@RequiredArgsConstructor
public class BroadMarketCollectJob implements ScheduledJob {
    private final BroadMarketService broadMarketService;

    @Override
    public String code() {
        return "broadMarketCollect";
    }

    @Override
    public String name() {
        return "大盘差量采集";
    }

    @Override
    public String description() {
        return "每30分钟差量采集 SteamDT 成交额快照、SteamDT 大盘 K 线与 CSQAQ 大盘 K 线（仅入库热窗口）";
    }

    @Override
    public String defaultCron() {
        return "0 0/30 * * * ?";
    }

    @Override
    public String execute() {
        return broadMarketService.refreshAll().getMessage();
    }
}
