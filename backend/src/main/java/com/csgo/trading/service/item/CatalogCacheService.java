package com.csgo.trading.service.item;

import com.csgo.trading.dto.item.MarketItemSearchDTO;
import com.csgo.trading.vo.item.CatalogCacheMetaVO;
import com.csgo.trading.vo.item.ItemCategoryVO;
import com.csgo.trading.vo.item.MarketItemVO;
import com.csgo.trading.vo.system.CacheStatusVO;

import java.util.List;
import java.util.Map;

/**
 * 饰品目录与分类 Redis/内存双层缓存服务接口。
 * 预热全量启用饰品索引与分类树至 Redis 及进程内 localMarketIndex，支撑购入页毫秒级联想搜索，避免高频扫库。
 */
public interface CatalogCacheService {
    /**
     * 预热分类树与全量饰品目录缓存，目录导入或分类变更后调用。
     * 依次执行 warmCategories 与 warmMarketCatalog，并更新 CATALOG_META 元信息。
     */
    void warmAll();

    /**
     * 从数据库加载一二级分类树并写入 Redis 分片键（L1 单键 + 各 L2 分片）与 CATEGORY_TREE。
     * 同步更新元数据中的分类数量与刷新时间。
     */
    void warmCategories();

    /**
     * 从数据库加载全部 status=1 的饰品目录轻量字段，写入 Redis 并更新进程内 localMarketIndex。
     * 用于联想搜索的内存扫描，同步更新元数据中的饰品数量与刷新时间。
     */
    void warmMarketCatalog();

    /**
     * 清空目录相关 Redis 缓存并置空进程内饰品索引。
     * 不自动重建，下次查询或搜索时按需预热。
     */
    void clearAll();

    /**
     * 获取分类树，优先读 Redis 分片缓存；缺失时从库加载并回填。
     * @return 一级分类树列表，含 children 二级节点
     */
    List<ItemCategoryVO> getCategoryTree();

    /**
     * 获取全量启用饰品搜索索引，优先进程内 localMarketIndex，其次 Redis 分片合并。
     * 缺失时触发 warmMarketCatalog 后返回。
     * @return 饰品搜索 DTO 列表（含 goodId、名称、hashName、分类、磨损等轻量字段）
     */
    List<MarketItemSearchDTO> getAllMarketItems();

    /**
     * 在全量饰品索引中进行关键词联想搜索，匹配中文名或 marketHashName（忽略大小写）。
     * 可按二级分类限定范围；结果按名称排序，最多返回 limit 条。
     * @param keyword 搜索关键词，为空或空白时返回空列表
     * @param categoryL2Id 二级分类 ID 过滤，为空则全目录
     * @param limit 最大返回条数
     * @return 匹配的饰品目录视图列表
     */
    List<MarketItemVO> search(String keyword, Long categoryL2Id, int limit);

    /**
     * 获取目录缓存元信息，含分类与饰品数量、最近预热时间等运维字段。
     * @return 目录缓存元数据视图；无缓存时返回空对象
     */
    CatalogCacheMetaVO getMeta();

    /**
     * 返回分类树与饰品目录两类缓存的运维状态，供管理后台监控页。
     * @return 缓存状态视图列表（category、market 各一项）
     */
    List<CacheStatusVO> getCacheStatusList();

    /**
     * 按类型手动刷新目录缓存。
     * @param cacheType 缓存类型：category（仅分类）、market（仅饰品目录）、all 或 catalog（全部）
     * @return 含 message 与更新后 meta 的操作结果 Map
     * @throws IllegalArgumentException 不支持的 cacheType
     */
    Map<String, Object> refresh(String cacheType);
}
