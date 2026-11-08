package com.csgo.trading.job.handler.market;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.market.BroadMarketService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 大盘月全量同步。每月全量同步 CSQAQ 与 SteamDT 大盘 K 线历史。
 * 代码就绪后在定时任务页登记一次才会按 Cron 执行。
 */
@Component
@RequiredArgsConstructor
public class BroadMarketMonthlyFullJob implements ScheduledJob {
    private final BroadMarketService broadMarketService;

    @Override
    public String code() {
        return "broadMarketMonthlyFull";
    }

    @Override
    public String name() {
        return "大盘月全量同步";
    }

    @Override
    public String description() {
        return "每月1日全量同步 CSQAQ 与 SteamDT 大盘 K 线历史";
    }

    @Override
    public String defaultCron() {
        return "0 0 4 1 * ?";
    }

    @Override
    public String execute() {
        return broadMarketService.refreshFull().getMessage();
    }
}
