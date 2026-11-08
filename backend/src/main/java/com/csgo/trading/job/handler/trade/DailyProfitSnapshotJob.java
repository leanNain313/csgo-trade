package com.csgo.trading.job.handler.trade;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.trade.DailyProfitCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 每日盈亏汇总。汇总卖出盈亏写入 Redis，供盈亏日历展示。
 * 代码就绪后在定时任务页登记一次才会按 Cron 执行。
 */
@Component
@RequiredArgsConstructor
public class DailyProfitSnapshotJob implements ScheduledJob {
    private final DailyProfitCacheService dailyProfitCacheService;

    @Override
    public String code() {
        return "dailyProfitSnapshot";
    }

    @Override
    public String name() {
        return "每日盈亏汇总";
    }

    @Override
    public String description() {
        return "汇总卖出盈亏写入 Redis，供盈亏日历展示";
    }

    @Override
    public String defaultCron() {
        return "0 0 0 * * ?";
    }

    @Override
    public String execute() {
        dailyProfitCacheService.rebuildAll();
        return "盈亏日历缓存已更新";
    }
}
