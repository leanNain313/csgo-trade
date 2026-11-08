-- 饰品 K 线。good_id 全局唯一，不同磨损是不同 good_id，因此每件饰品只进一张表。
-- 在 csgo_trading 库手工执行。

USE csgo_trading;

CREATE TABLE IF NOT EXISTS item_kline_factory_new (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    source VARCHAR(32) NOT NULL DEFAULT 'CSQAQ' COMMENT '数据来源',
    good_id INT NOT NULL COMMENT 'CSQAQ 饰品 good_id',
    period VARCHAR(16) NOT NULL COMMENT '周期 1hour/4hour/1day/1week',
    point_time_ms BIGINT NOT NULL COMMENT 'K 线时间，毫秒',
    open_price DECIMAL(18,6) NOT NULL COMMENT '开盘价',
    close_price DECIMAL(18,6) NOT NULL COMMENT '收盘价',
    high_price DECIMAL(18,6) NOT NULL COMMENT '最高价',
    low_price DECIMAL(18,6) NOT NULL COMMENT '最低价',
    volume BIGINT NULL COMMENT '成交量',
    turnover DECIMAL(18,2) NULL COMMENT '成交额',
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    UNIQUE KEY uk_item_kline_fn_point (good_id, period, point_time_ms),
    INDEX idx_item_kline_fn_period_time (good_id, period, point_time_ms)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='崭新出厂饰品 K 线';

CREATE TABLE IF NOT EXISTS item_kline_worn (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    source VARCHAR(32) NOT NULL DEFAULT 'CSQAQ' COMMENT '数据来源',
    good_id INT NOT NULL COMMENT 'CSQAQ 饰品 good_id',
    period VARCHAR(16) NOT NULL COMMENT '周期 1hour/4hour/1day/1week',
    point_time_ms BIGINT NOT NULL COMMENT 'K 线时间，毫秒',
    open_price DECIMAL(18,6) NOT NULL COMMENT '开盘价',
    close_price DECIMAL(18,6) NOT NULL COMMENT '收盘价',
    high_price DECIMAL(18,6) NOT NULL COMMENT '最高价',
    low_price DECIMAL(18,6) NOT NULL COMMENT '最低价',
    volume BIGINT NULL COMMENT '成交量',
    turnover DECIMAL(18,2) NULL COMMENT '成交额',
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    UNIQUE KEY uk_item_kline_worn_point (good_id, period, point_time_ms),
    INDEX idx_item_kline_worn_period_time (good_id, period, point_time_ms)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='有磨损且非崭新出厂的饰品 K 线';

CREATE TABLE IF NOT EXISTS item_kline_none (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    source VARCHAR(32) NOT NULL DEFAULT 'CSQAQ' COMMENT '数据来源',
    good_id INT NOT NULL COMMENT 'CSQAQ 饰品 good_id',
    period VARCHAR(16) NOT NULL COMMENT '周期 1hour/4hour/1day/1week',
    point_time_ms BIGINT NOT NULL COMMENT 'K 线时间，毫秒',
    open_price DECIMAL(18,6) NOT NULL COMMENT '开盘价',
    close_price DECIMAL(18,6) NOT NULL COMMENT '收盘价',
    high_price DECIMAL(18,6) NOT NULL COMMENT '最高价',
    low_price DECIMAL(18,6) NOT NULL COMMENT '最低价',
    volume BIGINT NULL COMMENT '成交量',
    turnover DECIMAL(18,2) NULL COMMENT '成交额',
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    UNIQUE KEY uk_item_kline_none_point (good_id, period, point_time_ms),
    INDEX idx_item_kline_none_period_time (good_id, period, point_time_ms)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='无磨损饰品 K 线';
