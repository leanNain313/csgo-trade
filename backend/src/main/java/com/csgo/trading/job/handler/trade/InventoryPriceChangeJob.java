package com.csgo.trading.job.handler.trade;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.trade.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 库存饰品涨跌采样。按登记后的 Cron 采样持仓库存市价，并与上一轮快照比较涨跌。
 * 个人中心用任务表里这一行的 Cron 计算对比周期。代码就绪后仍要在定时任务页登记一次才会执行。
 */
@Component
@RequiredArgsConstructor
public class InventoryPriceChangeJob implements ScheduledJob {
    /** 类型编码，个人中心按这个编码读取已登记任务的 Cron */
    public static final String CODE = "inventoryPriceChange";
    private final ProfileService profileService;

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String name() {
        return "库存饰品涨跌采样";
    }

    @Override
    public String description() {
        return "按任务周期采样持仓库存市价，并与上一轮快照比较涨跌，默认每小时";
    }

    @Override
    public String defaultCron() {
        return "0 0 * * * ?";
    }

    @Override
    public String execute() {
        return profileService.sampleInventoryPriceChanges();
    }
}
