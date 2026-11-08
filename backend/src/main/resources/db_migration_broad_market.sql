-- 大盘历史数据表：执行前请先 USE csgo_trading;

CREATE TABLE IF NOT EXISTS broad_market_sync_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source VARCHAR(32) NOT NULL,
    dataset VARCHAR(32) NOT NULL,
    period VARCHAR(16) NULL,
    request_url VARCHAR(1000) NOT NULL,
    request_params VARCHAR(1000) NULL,
    requested_at DATETIME(3) NOT NULL,
    finished_at DATETIME(3) NULL,
    http_status INT NULL,
    success TINYINT NOT NULL DEFAULT 0,
    error_code VARCHAR(64) NULL,
    error_message VARCHAR(1000) NULL,
    payload_hash CHAR(64) NULL,
    payload_json JSON NULL,
    row_count INT NULL,
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    INDEX idx_sync_source_dataset_period (source, dataset, period, id),
    INDEX idx_sync_created (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='大盘外部数据同步日志';

CREATE TABLE IF NOT EXISTS broad_market_kline (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source VARCHAR(32) NOT NULL,
    index_id BIGINT NOT NULL,
    period VARCHAR(16) NOT NULL,
    point_time_ms BIGINT NOT NULL,
    open_price DECIMAL(18,6) NOT NULL,
    close_price DECIMAL(18,6) NOT NULL,
    high_price DECIMAL(18,6) NOT NULL,
    low_price DECIMAL(18,6) NOT NULL,
    volume BIGINT NULL,
    sync_log_id BIGINT NULL,
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_broad_kline_point (source, index_id, period, point_time_ms),
    INDEX idx_broad_kline_period_time (index_id, period, point_time_ms),
    CONSTRAINT fk_broad_kline_sync_log FOREIGN KEY (sync_log_id) REFERENCES broad_market_sync_log(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='大盘指数 K 线';

CREATE TABLE IF NOT EXISTS broad_market_stat_snapshot (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source VARCHAR(32) NOT NULL,
    stat_date DATE NOT NULL,
    observed_at DATETIME(3) NOT NULL,
    upstream_update_time BIGINT NULL,
    broad_market_index DECIMAL(18,6) NULL,
    diff_yesterday DECIMAL(18,6) NULL,
    diff_yesterday_ratio DECIMAL(12,6) NULL,
    today_turnover DECIMAL(18,2) NULL,
    today_trade_num BIGINT NULL,
    today_add_num BIGINT NULL,
    today_add_valuation DECIMAL(18,2) NULL,
    today_trade_amount_ratio DECIMAL(12,6) NULL,
    today_trade_volume_ratio DECIMAL(12,6) NULL,
    today_add_num_ratio DECIMAL(12,6) NULL,
    today_add_amount_ratio DECIMAL(12,6) NULL,
    survive_num BIGINT NULL,
    holders_num BIGINT NULL,
    rise_fall_type VARCHAR(16) NULL,
    rise_fall_days INT NULL,
    performance_score INT NULL,
    raw_sync_log_id BIGINT NULL,
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    INDEX idx_broad_stat_source_date (source, stat_date, observed_at),
    CONSTRAINT fk_broad_stat_sync_log FOREIGN KEY (raw_sync_log_id) REFERENCES broad_market_sync_log(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='大盘统计快照';

CREATE TABLE IF NOT EXISTS broad_market_daily_turnover (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source VARCHAR(32) NOT NULL,
    stat_date DATE NOT NULL,
    latest_turnover DECIMAL(18,2) NOT NULL DEFAULT 0,
    first_turnover DECIMAL(18,2) NOT NULL DEFAULT 0,
    turnover_delta DECIMAL(18,2) NOT NULL DEFAULT 0,
    latest_trade_num BIGINT NULL,
    latest_add_num BIGINT NULL,
    latest_add_valuation DECIMAL(18,2) NULL,
    first_observed_at DATETIME(3) NOT NULL,
    last_observed_at DATETIME(3) NOT NULL,
    snapshot_count INT NOT NULL DEFAULT 0,
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_broad_daily_turnover (source, stat_date),
    INDEX idx_broad_daily_turnover_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='大盘每日成交额汇总';
