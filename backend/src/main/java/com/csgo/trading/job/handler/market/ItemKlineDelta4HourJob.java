package com.csgo.trading.job.handler.market;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.market.ItemKlineService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 关注饰品 4 小时 K 差量。用已入库时 K 聚合近 2 天的 4 小时 K。
 * 代码就绪后在定时任务页登记一次才会按 Cron 执行。
 */
@Component
@RequiredArgsConstructor
public class ItemKlineDelta4HourJob implements ScheduledJob {
    private final ItemKlineService itemKlineService;

    @Override
    public String code() {
        return "itemKlineDelta4Hour";
    }

    @Override
    public String name() {
        return "关注饰品4小时K差量";
    }

    @Override
    public String description() {
        return "每30分钟用已入库时K，按近2天窗口聚合平台已关注饰品的4小时K";
    }

    @Override
    public String defaultCron() {
        return "0 5/30 * * * ?";
    }

    @Override
    public String execute() {
        return itemKlineService.runWatchedDelta("4hour");
    }
}
