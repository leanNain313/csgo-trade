package com.csgo.trading.service.item;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.vo.item.ItemCategoryVO;
import com.csgo.trading.vo.item.MarketItemVO;

import java.util.Collection;
import java.util.List;

/**
 * CSGO 饰品一二级分类（ItemCategory）管理服务接口。
 * 维护步枪、手枪、刀具等层级分类树，购入时选择二级分类；与遗留 ItemType 通过 legacyItemTypeId 映射。
 */
public interface ItemCategoryService {
    /**
     * 获取完整的一二级分类树，用于购入页分类选择与目录筛选。
     * 优先读 CatalogCacheService / Redis 分类树缓存，缺失时从数据库构建并回填。
     * @return 一级分类列表，每个节点含 children 二级分类
     */
    List<ItemCategoryVO> getTree();

    /**
     * 查询二级分类列表，可按一级分类父 ID 过滤。
     * 结果缓存至 Redis 键 categoryLevel2(parentId)。
     * @param parentId 一级分类 ID，为空则返回全部二级分类
     * @return 二级分类视图列表
     */
    List<ItemCategoryVO> listLevel2(Long parentId);

    /**
     * 新增分类节点（一级或二级）。
     * 写入数据库后驱逐分类 Redis 缓存并预热 CatalogCacheService 分类树。
     * @param vo 分类视图，含 level、categoryName、parentId、sortOrder 等
     */
    void save(ItemCategoryVO vo);

    /**
     * 更新已有分类节点信息。
     * 更新后驱逐分类 Redis 缓存并预热目录分类缓存。
     * @param vo 含主键 id 及待更新字段的分类视图
     */
    void update(ItemCategoryVO vo);

    /**
     * 删除分类节点。
     * 删除后驱逐分类 Redis 缓存并预热目录分类缓存。
     * @param id 分类主键 ID
     */
    void delete(Long id);

    /**
     * 把另一个分类差量并入发起合并的分类，并只保留发起方。
     * 被并入分类上尚未关联到发起方的饰品会补上关联，重复的不再插一行；
     * 然后删除被并入分类，它的下级改挂到发起方下面。
     * @param keeperId 发起合并、最终保留的分类
     * @param absorbedId 被并入并删除的分类
     * @throws RuntimeException 分类不存在，或试图和自己合并
     */
    void merge(Long keeperId, Long absorbedId);

    /**
     * 将遗留 ItemType 绑定到指定二级分类，用于统计维度迁移与购入时自动解析 itemTypeId。
     * 先将原绑定该 ItemType 的其他二级分类解绑，再写入新的 legacyItemTypeId。
     * @param itemTypeId 遗留饰品类型 ID
     * @param categoryL2Id 目标二级分类 ID
     * @throws RuntimeException 分类不存在
     */
    void bindLegacyType(Long itemTypeId, Long categoryL2Id);

    /**
     * 分页查询分类列表，供分类管理页展示。
     * 每行带上级分类名称，以及直接关联的目录饰品数量。
     * @param current 页码，从 1 开始
     * @param size 每页条数
     * @param keyword 分类名称关键字，可空
     * @return 分页分类视图
     */
    PageResult<ItemCategoryVO> page(Long current, Long size, String keyword);

    /**
     * 分类关联弹窗中的目录饰品分页。
     * 勾选状态用 {@code linked} 表示该饰品是否已属于当前分类。
     * @param categoryId 分类 ID
     * @param current 页码
     * @param size 每页条数
     * @param keyword 饰品名称关键字，可空
     * @param linkedOnly 为 true 时只返回已关联饰品
     * @return 目录饰品分页
     * @throws RuntimeException 分类不存在
     */
    PageResult<MarketItemVO> pageItems(Long categoryId, Long current, Long size, String keyword, Boolean linkedOnly);

    /**
     * 勾选或取消某目录饰品与分类的关联。
     * 一条饰品可以同时属于多个分类，取消只删当前分类这一条。
     * @param categoryId 分类 ID
     * @param marketItemId 目录饰品主键
     * @param linked true 关联，false 取消
     * @throws RuntimeException 分类或饰品不存在
     */
    void setItemLinked(Long categoryId, Long marketItemId, boolean linked);

    /**
     * 为目录饰品补上给定分类关联，已有的其它分类不动。
     * 目录导入写入一二级字段后调用，避免覆盖后来手工加的分类。
     * @param marketItemId 目录饰品主键
     * @param categoryIds 需要确保存在的分类 ID，空值会跳过
     */
    void ensureLinks(Long marketItemId, Collection<Long> categoryIds);

    /**
     * 把选中的分类展开成自身及全部下级。
     * 多个分类之间是「或」：命中其中任意一个（含下级）即算匹配。空集合表示不筛选。
     * @param categoryIds 用户选中的分类，可空
     * @return 展开后的分类 ID，去重且保持插入顺序
     */
    List<Long> expandWithDescendants(Collection<Long> categoryIds);

    /**
     * 取该目录饰品已关联分类里的一条二级分类，写入库存 {@code category_l2_id}。
     * 没有二级分类时返回 null。
     * @param marketItemId 目录饰品主键
     * @return 二级分类 ID，没有则为 null
     */
    Long resolveLinkedLevel2Id(Long marketItemId);

    /**
     * 从已关联分类的旧类型绑定解析库存 {@code item_type_id}。
     * 优先层级更高的分类；都没有绑定时用 fallback，再没有则用 1。
     * @param marketItemId 目录饰品主键
     * @param fallbackTypeId 请求里带来的旧类型，可空
     * @return 旧类型 ID
     */
    Long resolveLegacyItemTypeId(Long marketItemId, Long fallbackTypeId);
}
