package com.csgo.trading.mapper.monitor;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.monitor.ItemMonitor;

/**
 * 饰品监控记录数据访问层，映射表 {@code item_monitor}。
 * <p>
 * 只提供 MyBatis-Plus 基础 CRUD。目录快照拷贝、同分组去重和创建人隔离
 * 放在 {@link com.csgo.trading.service.monitor.impl.ItemMonitorServiceImpl}。
 * </p>
 */
public interface ItemMonitorMapper extends BaseMapper<ItemMonitor> {
}
