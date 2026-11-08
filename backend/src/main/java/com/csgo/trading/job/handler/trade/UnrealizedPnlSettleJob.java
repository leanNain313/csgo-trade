package com.csgo.trading.job.handler.trade;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.trade.InventoryUnrealizedDailyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 库存浮盈日结。每日结算昨日库存浮盈。
 * 代码就绪后在定时任务页登记一次才会按 Cron 执行。
 */
@Component
@RequiredArgsConstructor
public class UnrealizedPnlSettleJob implements ScheduledJob {
    private final InventoryUnrealizedDailyService inventoryUnrealizedDailyService;

    @Override
    public String code() {
        return "unrealizedPnlSettle";
    }

    @Override
    public String name() {
        return "库存浮盈日结";
    }

    @Override
    public String description() {
        return "每日0点结算昨日库存浮盈";
    }

    @Override
    public String defaultCron() {
        return "0 0 0 * * ?";
    }

    @Override
    public String execute() {
        return "库存浮盈日结完成，记录数: " + inventoryUnrealizedDailyService.settleAll();
    }
}
