package com.csgo.trading.job.handler.market;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.market.ItemKlineService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 关注饰品周 K 差量。用已入库时 K 聚合近 3 周的周 K。
 * 代码就绪后在定时任务页登记一次才会按 Cron 执行。
 */
@Component
@RequiredArgsConstructor
public class ItemKlineDeltaWeekJob implements ScheduledJob {
    private final ItemKlineService itemKlineService;

    @Override
    public String code() {
        return "itemKlineDeltaWeek";
    }

    @Override
    public String name() {
        return "关注饰品周K差量";
    }

    @Override
    public String description() {
        return "每30分钟用已入库时K，按近3周窗口聚合平台已关注饰品的周K";
    }

    @Override
    public String defaultCron() {
        return "0 15/30 * * * ?";
    }

    @Override
    public String execute() {
        return itemKlineService.runWatchedDelta("1week");
    }
}
