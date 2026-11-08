package com.csgo.trading.job.handler.item;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.item.CatalogCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 目录缓存预热。把分类树与全量饰品目录加载到 Redis。
 * 代码就绪后在定时任务页登记一次才会按 Cron 执行。
 */
@Component
@RequiredArgsConstructor
public class CatalogCacheWarmupJob implements ScheduledJob {
    private final CatalogCacheService catalogCacheService;

    @Override
    public String code() {
        return "catalogCacheWarmup";
    }

    @Override
    public String name() {
        return "目录缓存预热";
    }

    @Override
    public String description() {
        return "将分类树与全量饰品目录加载到 Redis";
    }

    @Override
    public String defaultCron() {
        return "0 0 1 * * ?";
    }

    @Override
    public String execute() {
        catalogCacheService.warmAll();
        return "目录缓存预热完成";
    }
}
