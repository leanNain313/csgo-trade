package com.csgo.trading.service.item;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.vo.item.MarketItemVO;

import java.util.List;
import java.util.Map;

/**
 * CSGO 饰品市场目录（MarketItem）管理服务接口。
 * 维护全站可购入的饰品目录（goodId、中文名、marketHashName、分类、磨损等），支撑购入时从目录选品与联想搜索。
 */
public interface MarketItemService {
    /**
     * 饰品名称联想搜索，用于购入页输入框下拉建议。
     * 未带分类时优先走 CatalogCacheService 内存/Redis 全量索引；带分类时直接查关联表，避免单二级分类缓存漏掉多分类。
     * @param keyword 用户输入的关键词，匹配中文名或 marketHashName
     * @param categoryIds 逗号分隔的分类 ID，命中自身或下级即算，为空则全目录搜索
     * @param limit 最大返回条数，内部上限 50
     * @return 匹配的饰品目录视图列表
     */
    List<MarketItemVO> suggest(String keyword, String categoryIds, int limit);

    /**
     * 分页查询饰品目录，供管理后台维护全站可购入饰品列表。
     * 支持关键词、多个分类及启用状态筛选；结果自动补全缺失的图片 URL。
     * @param current 当前页码，从 1 开始
     * @param size 每页条数
     * @param keyword 名称或 hashName 模糊匹配，为空则不过滤
     * @param categoryIds 逗号分隔的分类 ID，命中自身或下级即算，为空则不过滤
     * @param status 启用状态：1 启用、0 停用，为空则不过滤
     * @return 分页饰品目录视图
     */
    PageResult<MarketItemVO> page(Long current, Long size, String keyword, String categoryIds, Integer status);

    /**
     * 按悠悠有品 goodId 获取饰品目录实体，购入与绑定时校验目录有效性。
     * 优先读 Redis 单条缓存；返回前确保 imageUrl 已补全并回写缓存。
     * @param goodId 悠悠有品饰品唯一 ID（CSQAQ good_id）
     * @return 饰品目录实体；goodId 为 null 或目录中不存在时返回 null
     */
    MarketItem getByGoodId(Integer goodId);

    /**
     * 更新饰品目录的一二级分类归属，用于管理员纠正自动分类结果。
     * 更新后驱逐该 goodId 的 Redis 单条缓存并预热全量目录缓存。
     * @param id 饰品目录表主键 ID（非 goodId）
     * @param categoryL1Id 新的一级分类 ID
     * @param categoryL2Id 新的二级分类 ID
     * @throws RuntimeException 饰品不存在
     */
    void updateCategory(Long id, Long categoryL1Id, Long categoryL2Id);

    /**
     * 更新饰品目录启用状态，停用后用户无法从目录购入该饰品。
     * 更新后驱逐 Redis 单条缓存并预热全量目录缓存。
     * @param id 饰品目录表主键 ID
     * @param status 启用状态：1 启用、0 停用
     * @throws RuntimeException 饰品不存在
     */
    void updateStatus(Long id, Integer status);

    /**
     * 从本地 JSON 文件批量导入或更新饰品目录，并刷新分类与目录 Redis 缓存。
     * @param filePath 本地 JSON 文件绝对或相对路径，内容为 CSQAQ 饰品列表
     * @return 导入统计 Map：total、inserted、updated、durationMs
     */
    Map<String, Object> importFromFile(String filePath);

    /**
     * 调用 CSQAQ 外部 API 拉取全量饰品 ID 列表，用于触发远端目录同步（具体落库由 API 客户端完成）。
     * @return API 调用返回的统计或结果 Map
     */
    Map<String, Object> syncFromApi();
}
