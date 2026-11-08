package com.csgo.trading.job.handler.market;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.market.ItemKlineService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 关注饰品时 K 差量。把平台已关注饰品的时 K 差量抓取入队。
 * 代码就绪后在定时任务页登记一次才会按 Cron 执行。
 */
@Component
@RequiredArgsConstructor
public class ItemKlineDeltaHourJob implements ScheduledJob {
    private final ItemKlineService itemKlineService;

    @Override
    public String code() {
        return "itemKlineDeltaHour";
    }

    @Override
    public String name() {
        return "关注饰品时K差量";
    }

    @Override
    public String description() {
        return "每30分钟把平台已关注饰品的时K差量抓取入队，由爬取服务拉取后入库";
    }

    @Override
    public String defaultCron() {
        return "0 0/30 * * * ?";
    }

    @Override
    public String execute() {
        return itemKlineService.runWatchedDelta("1hour");
    }
}
