package com.csgo.trading.mapper.monitor;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.monitor.ItemMonitorGroup;

/**
 * 饰品监控分组数据访问层，映射表 {@code item_monitor_group}。
 * <p>
 * 只提供 MyBatis-Plus 基础 CRUD。按用户隔离、重名校验和级联删除分组内饰品
 * 放在 {@link com.csgo.trading.service.monitor.impl.ItemMonitorGroupServiceImpl}，不在本接口写业务条件。
 * </p>
 */
public interface ItemMonitorGroupMapper extends BaseMapper<ItemMonitorGroup> {
}
