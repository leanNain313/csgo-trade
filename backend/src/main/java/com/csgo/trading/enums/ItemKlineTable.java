package com.csgo.trading.enums;

import cn.hutool.core.util.StrUtil;

/**
 * 饰品 K 线分表。good_id 唯一，磨损不同则 good_id 不同，因此一个 good_id 只对应一张表。
 */
public enum ItemKlineTable {
    /** 崭新出厂 */
    FACTORY_NEW("item_kline_factory_new"),
    /** 有磨损且不是崭新出厂 */
    WORN("item_kline_worn"),
    /** 没有磨损 */
    NONE("item_kline_none");

    private static final String FACTORY_NEW_WEAR = "崭新出厂";

    private final String tableName;

    ItemKlineTable(String tableName) {
        this.tableName = tableName;
    }

    /**
     * @return 白名单表名，只允许枚举内的三张表
     */
    public String getTableName() {
        return tableName;
    }

    /**
     * 按磨损选择表。空磨损进无磨损表，崭新出厂单独一张，其余有磨损进磨损表。
     * @param wearLevel 目录或监控快照上的磨损
     * @return 目标表
     */
    public static ItemKlineTable fromWear(String wearLevel) {
        if (StrUtil.isBlank(wearLevel)) {
            return NONE;
        }
        if (FACTORY_NEW_WEAR.equals(wearLevel.trim())) {
            return FACTORY_NEW;
        }
        return WORN;
    }
}
