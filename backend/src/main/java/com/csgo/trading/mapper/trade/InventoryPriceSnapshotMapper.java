package com.csgo.trading.mapper.trade;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.trade.InventoryPriceSnapshot;

/**
 * 库存饰品市价采样数据访问，映射表 {@code inventory_price_snapshot}。
 * <p>
 * 定时任务按用户写入一轮快照，个人中心读取该用户最新批次，并按 goodId 找回上一轮价格。
 * 复杂条件使用服务层的条件构造器，这里不额外写 SQL。
 * </p>
 */
public interface InventoryPriceSnapshotMapper extends BaseMapper<InventoryPriceSnapshot> {
}
