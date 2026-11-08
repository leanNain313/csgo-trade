package com.csgo.trading.mapper.trade;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.entity.trade.Item;
import com.csgo.trading.vo.trade.ItemVO;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 用户库存饰品数据访问层，映射数据库表 {@code item} 至实体 {@link Item}。
 * <p>
 * 继承 MyBatis-Plus {@link BaseMapper} 提供基础 CRUD，并扩展联表查询方法，
 * 聚合购入流水与市场市价，支撑库存列表、分页筛选及未实现盈亏展示。
 * 典型用法：由 {@link com.csgo.trading.service.trade.impl.ItemServiceImpl} 注入调用。
 * </p>
 */
public interface ItemMapper extends BaseMapper<Item> {

    /**
     * 查询用户全部持有中（未卖出）饰品的库存视图列表。
     * @param userId 用户 ID
     * @return 包含购入价、当前市价及未实现盈亏的饰品视图列表
     */
    List<ItemVO> getInventoryItems(@Param("userId") Long userId);

    /**
     * 分页查询用户持有中饰品，支持按类型与名称筛选。
     * @param page       MyBatis-Plus 分页对象
     * @param userId     用户 ID
     * @param itemTypeId 饰品类型 ID 筛选，null 表示不限
     * @param itemName   饰品名称模糊匹配，null 表示不限
     * @return 当前页的库存饰品视图列表
     */
    List<ItemVO> getInventoryPage(Page<ItemVO> page,
                                  @Param("userId") Long userId,
                                  @Param("itemTypeId") Long itemTypeId,
                                  @Param("itemName") String itemName);

    /**
     * 查询单件饰品的完整信息，含购入价格与时间。
     * @param itemId 饰品实例 ID
     * @param userId 用户 ID（用于权限校验，确保只能查自己的饰品）
     * @return 饰品视图，不存在或不属于该用户时返回 null
     */
    ItemVO getItemWithPurchaseInfo(@Param("itemId") Long itemId, @Param("userId") Long userId);

    /**
     * 查询所有存在持有中库存的用户 ID 列表。
     * <p>
     * 供定时任务（如未实现盈亏采样、市价刷新）批量遍历有库存的用户。
     * </p>
     * @return 去重后的用户 ID 列表
     */
    List<Long> listInventoryUserIds();
}
