package com.csgo.trading.service.item;

import java.util.Map;

/**
 * CSGO 饰品目录批量导入服务接口。
 * 从 CSQAQ JSON 文件解析饰品列表，自动分类并 upsert 至 market_item 表，同时维护分类树与遗留 ItemType 映射。
 */
public interface ItemCatalogImportService {
    /**
     * 从本地 JSON 文件导入或更新全站饰品目录。
     * 按饰品中文名自动推断一二级分类与磨损、StatTrak、纪念品属性；批量 insert/update 后迁移遗留类型并刷新 Redis 目录缓存。
     * @param filePath 本地 JSON 文件路径，支持数组或对象格式的 CSQAQ 饰品数据
     * @return 导入统计 Map：total（文件条数）、inserted、updated、durationMs
     * @throws RuntimeException 文件不存在或解析/写入失败
     */
    Map<String, Object> importFromFile(String filePath);

    /**
     * 将遗留 item_type 表中的类型名称自动映射到二级分类的 legacyItemTypeId。
     * 用于目录导入后或系统升级时统一统计维度，避免购入记录的 itemTypeId 与分类树脱节。
     */
    void migrateLegacyItemTypes();
}
