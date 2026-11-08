package com.csgo.trading.job.handler.monitor;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.monitor.MonitorPriceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 监控饰品市价刷新。刷新饰品监控表中的市场价格，写入与库存共用的缓存。
 * 代码就绪后在定时任务页登记一次才会按 Cron 执行。
 */
@Component
@RequiredArgsConstructor
public class MonitorPriceRefreshJob implements ScheduledJob {
    private final MonitorPriceService monitorPriceService;

    @Override
    public String code() {
        return "monitorPriceRefresh";
    }

    @Override
    public String name() {
        return "监控饰品市价刷新";
    }

    @Override
    public String description() {
        return "每两分钟刷新饰品监控表中的市场价格，写入与库存共用的 10 分钟缓存";
    }

    @Override
    public String defaultCron() {
        return "0 0/2 * * * ?";
    }

    @Override
    public String execute() {
        return monitorPriceService.refreshMaintainedPrices();
    }
}
