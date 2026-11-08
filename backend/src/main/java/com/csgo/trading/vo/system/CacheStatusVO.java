package com.csgo.trading.vo.system;

import lombok.Data;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 缓存状态视图对象。
 * <p>
 * 描述系统中某一类缓存（如市价缓存、目录缓存）的加载状态、
 * 条目数量、TTL 及最近刷新时间，用于缓存监控与管理页面。
 * </p>
 */
@Data
@Schema(description = "缓存状态视图对象")
public class CacheStatusVO {
    /** 缓存类型标识，如 {@code market-price}、{@code catalog} */
    @Schema(description = "缓存类型标识，如 market-price、catalog")
    private String cacheType;
    /** 缓存键或命名空间 */
    @Schema(description = "缓存键或命名空间")
    private String cacheKey;
    /** 缓存是否已加载到内存 */
    @Schema(description = "缓存是否已加载到内存")
    private boolean loaded;
    /** 缓存中的条目数量 */
    @Schema(description = "缓存中的条目数量")
    private Long itemCount;
    /** 缓存过期时间（秒），null 表示永不过期 */
    @Schema(description = "缓存过期时间（秒），null 表示永不过期")
    private Long ttlSeconds;
    /** 最近一次刷新缓存的时间 */
    @Schema(description = "最近一次刷新缓存的时间")
    private LocalDateTime lastRefreshAt;
    /** 缓存用途的文字描述 */
    @Schema(description = "缓存用途的文字描述")
    private String description;
}
