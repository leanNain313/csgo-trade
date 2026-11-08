-- 添加操作日志表
USE csgo_trading;

CREATE TABLE IF NOT EXISTS operation_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT COMMENT '用户ID',
    username VARCHAR(50) COMMENT '用户名',
    operation VARCHAR(50) NOT NULL COMMENT '操作类型',
    method VARCHAR(200) COMMENT '方法名',
    params TEXT COMMENT '请求参数',
    result TEXT COMMENT '返回结果',
    ip VARCHAR(50) COMMENT 'IP地址',
    ip_country VARCHAR(50) COMMENT '国家',
    ip_region VARCHAR(50) COMMENT '省份/地区',
    ip_city VARCHAR(50) COMMENT '城市',
    ip_isp VARCHAR(100) COMMENT '运营商',
    ip_location VARCHAR(200) COMMENT '归属地摘要',
    status VARCHAR(20) COMMENT '状态 SUCCESS/FAIL',
    error_msg TEXT COMMENT '错误信息',
    execution_time BIGINT COMMENT '执行时间(毫秒)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_user_id (user_id),
    INDEX idx_operation (operation),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- 库存每日浮盈记录表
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
