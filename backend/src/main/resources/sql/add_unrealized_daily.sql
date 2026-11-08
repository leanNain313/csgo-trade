USE csgo_trading;

CREATE TABLE IF NOT EXISTS inventory_unrealized_daily (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    stat_date DATE NOT NULL COMMENT '统计日期',
    closing_pnl DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '当日结算浮盈',
    max_pnl DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '当日最高浮盈',
    min_pnl DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '当日最低浮盈',
    last_pnl DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '最近一次采样浮盈',
    sample_count INT NOT NULL DEFAULT 0 COMMENT '采样次数',
    settled TINYINT NOT NULL DEFAULT 0 COMMENT '是否已结算 0-否 1-是',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_user_date (user_id, stat_date),
    INDEX idx_stat_date (stat_date),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存每日浮盈记录';
