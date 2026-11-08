package com.csgo.trading.job.handler.market;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.market.BroadMarketService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 大盘周差量同步。每周用差量同步补漏。
 * 代码就绪后在定时任务页登记一次才会按 Cron 执行。
 */
@Component
@RequiredArgsConstructor
public class BroadMarketWeeklySyncJob implements ScheduledJob {
    private final BroadMarketService broadMarketService;

    @Override
    public String code() {
        return "broadMarketWeeklySync";
    }

    @Override
    public String name() {
        return "大盘周差量同步";
    }

    @Override
    public String description() {
        return "每周日差量同步大盘数据，用于补漏";
    }

    @Override
    public String defaultCron() {
        return "0 0 3 ? * SUN";
    }

    @Override
    public String execute() {
        return broadMarketService.refreshAll().getMessage();
    }
}
