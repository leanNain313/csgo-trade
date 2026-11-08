-- 饰品监控：分组表 + 监控表
-- 在 csgo_trading 库手工执行。两表均按 user_id 做数据隔离。
-- 监控表的 name、market_hash_name、image_url、wear_level 从 market_item 拷贝，目录后续变更不影响已关注快照。

USE csgo_trading;

CREATE TABLE IF NOT EXISTS item_monitor_group (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '创建人ID，数据隔离依据',
    group_name VARCHAR(64) NOT NULL COMMENT '分组名称，同一用户下唯一',
    remark VARCHAR(500) NULL COMMENT '备注',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序，越小越靠前',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_item_monitor_group_user_name (user_id, group_name),
    INDEX idx_item_monitor_group_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='饰品监控分组表';

CREATE TABLE IF NOT EXISTS item_monitor (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '创建人ID，数据隔离依据',
    group_id BIGINT NOT NULL COMMENT '监控分组ID',
    good_id INT NOT NULL COMMENT 'CSQAQ 饰品 good_id',
    name VARCHAR(300) NOT NULL COMMENT '饰品中文名（冗余自 market_item.name）',
    market_hash_name VARCHAR(300) NULL COMMENT '饰品英文名/Steam市场哈希名（冗余自 market_item.market_hash_name）',
    image_url VARCHAR(500) NULL COMMENT '饰品缩略图（冗余自 market_item.image_url）',
    wear_level VARCHAR(20) NULL COMMENT '磨损等级（冗余自 market_item.wear_level）',
    remark VARCHAR(500) NULL COMMENT '备注',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序，越小越靠前',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1监控中 0暂停',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_item_monitor_user_group_good (user_id, group_id, good_id),
    INDEX idx_item_monitor_user (user_id),
    INDEX idx_item_monitor_group (group_id),
    INDEX idx_item_monitor_good (good_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='饰品监控表';
