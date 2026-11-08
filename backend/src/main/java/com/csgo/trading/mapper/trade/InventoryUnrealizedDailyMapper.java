package com.csgo.trading.mapper.trade;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.trade.InventoryUnrealizedDaily;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 库存未实现盈亏日快照数据访问层，映射数据库表 {@code inventory_unrealized_daily}
 * 至实体 {@link InventoryUnrealizedDaily}。
 * <p>
 * 继承 MyBatis-Plus {@link BaseMapper} 提供基础 CRUD，用于未实现盈亏日历
 * 数据的持久化与查询。定时任务每日写入/更新快照记录，前端按日期范围读取展示。
 * 典型用法：由未实现盈亏相关的 Service 与定时 Job 注入调用。
 * </p>
 */
public interface InventoryUnrealizedDailyMapper extends BaseMapper<InventoryUnrealizedDaily> {

    /**
     * 查询所有已有未实现盈亏快照记录的用户 ID 列表。
     * <p>
     * 供定时任务增量处理时使用，仅遍历曾经产生过快照的用户。
     * </p>
     * @return 去重后的用户 ID 列表
     */
    @Select("SELECT DISTINCT user_id FROM inventory_unrealized_daily")
    List<Long> listUserIds();
}
