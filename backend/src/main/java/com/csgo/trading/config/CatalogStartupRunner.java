package com.csgo.trading.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.config.properties.CatalogProperties;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.mapper.item.MarketItemMapper;
import com.csgo.trading.service.item.CatalogCacheService;
import com.csgo.trading.service.item.ItemCatalogImportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 饰品目录启动初始化 Runner，在应用就绪后执行一次目录导入与缓存预热。
 * 执行顺序为 20，确保数据库连接和 Redis 等基础设施已就绪后再运行。
 * 根据 {@link CatalogProperties} 配置决定是否自动导入本地 JSON 目录文件。
 */
@Slf4j
@Component
@Order(20)
@RequiredArgsConstructor
public class CatalogStartupRunner implements ApplicationRunner {

    private final MarketItemMapper marketItemMapper;
    private final ItemCatalogImportService catalogImportService;
    private final CatalogProperties catalogProperties;
    private final CatalogCacheService catalogCacheService;

    /**
     * 应用启动后执行的目录初始化主逻辑。
     * 若开启自动导入且 market_item 表为空，则从配置的本地 JSON 文件导入全量饰品目录。
     * 目录已存在时跳过导入，但会执行旧版 item_type 字段迁移以兼容历史数据。
     * 最后调用缓存预热，将分类树与饰品列表加载到 Redis 以加速首次访问。
     * @param args Spring Boot 启动参数，本 Runner 未使用
     */
    @Override
    public void run(ApplicationArguments args) {
        if (catalogProperties.isAutoImportOnStartup()) {
            Long count = marketItemMapper.selectCount(new LambdaQueryWrapper<>());
            if (count == null || count == 0) {
                log.info("饰品目录为空，开始自动导入...");
                try {
                    catalogImportService.importFromFile(catalogProperties.getImportPath());
                } catch (Exception e) {
                    log.warn("自动导入饰品目录失败: {}", e.getMessage());
                }
            } else {
                log.info("饰品目录已存在 {} 条，跳过自动导入", count);
                catalogImportService.migrateLegacyItemTypes();
            }
        }
        warmCacheIfNeeded();
    }

    /**
     * 在存在有效饰品数据时将分类树与全量目录预热到 Redis 缓存。
     * 仅统计 status=1（启用）的饰品记录，避免为空库或无有效数据时做无意义的缓存写入。
     * 预热失败仅记录警告日志，不阻断应用正常启动。
     */
    private void warmCacheIfNeeded() {
        try {
            Long count = marketItemMapper.selectCount(
                    new LambdaQueryWrapper<MarketItem>().eq(MarketItem::getStatus, 1));
            if (count != null && count > 0) {
                catalogCacheService.warmAll();
                log.info("启动时目录缓存预热完成");
            }
        } catch (Exception e) {
            log.warn("启动时目录缓存预热失败: {}", e.getMessage());
        }
    }
}
