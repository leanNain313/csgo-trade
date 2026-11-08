package com.csgo.trading.vo.item;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 目录缓存元信息视图对象。
 * <p>
 * 描述市场饰品目录与分类数据在内存缓存中的刷新状态与规模，
 * 供管理员或运维接口查看缓存健康度，判断是否需要手动触发同步。
 * </p>
 */
@Data
@Schema(description = "目录缓存元信息视图对象")
public class CatalogCacheMetaVO {
    /** 分类数据最后一次刷新时间 */
    @Schema(description = "分类数据最后一次刷新时间")
    private LocalDateTime categoryRefreshedAt;
    /** 市场目录数据最后一次刷新时间 */
    @Schema(description = "市场目录数据最后一次刷新时间")
    private LocalDateTime marketRefreshedAt;
    /** 缓存中的分类条目总数 */
    @Schema(description = "缓存中的分类条目总数")
    private Integer categoryCount;
    /** 缓存中的市场饰品条目总数 */
    @Schema(description = "缓存中的市场饰品条目总数")
    private Integer marketCount;
    /** 扩展信息，如缓存版本、数据源等附加键值对 */
    @Schema(description = "扩展信息，如缓存版本、数据源等附加键值对")
    private Map<String, Object> extra;
}
