package com.csgo.trading.job.handler.trade;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.trade.InventoryUnrealizedDailyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 库存浮盈采样。按周期查询市价并记录当日库存浮盈高低点。
 * 代码就绪后在定时任务页登记一次才会按 Cron 执行。
 */
@Component
@RequiredArgsConstructor
public class UnrealizedPnlSampleJob implements ScheduledJob {
    private final InventoryUnrealizedDailyService inventoryUnrealizedDailyService;

    @Override
    public String code() {
        return "unrealizedPnlSample";
    }

    @Override
    public String name() {
        return "库存浮盈采样";
    }

    @Override
    public String description() {
        return "每30分钟查询市价并记录当日库存浮盈高低点";
    }

    @Override
    public String defaultCron() {
        return "0 0/30 * * * ?";
    }

    @Override
    public String execute() {
        return "库存浮盈采样完成，用户数: " + inventoryUnrealizedDailyService.sampleAll();
    }
}
