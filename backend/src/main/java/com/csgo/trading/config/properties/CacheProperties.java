package com.csgo.trading.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Redis 缓存 TTL（过期时间）配置属性类。
 * 绑定 {@code cache} 前缀的配置项，为不同业务缓存场景提供可调整的存活时长。
 * 被 {@link com.csgo.trading.service.item.CatalogCacheService} 等缓存服务读取并应用到 Redis key。
 */
@Data
@Component
@ConfigurationProperties(prefix = "cache")
public class CacheProperties {

    /** 分类树及二级分类列表缓存时长（小时），默认 24 小时 */
    private long categoryTtlHours = 24;
    /** 单个饰品详情及搜索建议缓存时长（小时），默认 24 小时 */
    private long marketItemTtlHours = 24;
    /** 搜索建议缓存较短 TTL（分钟），因关键词组合较多需更频繁刷新，默认 30 分钟 */
    private long suggestTtlMinutes = 30;
}
