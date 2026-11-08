-- 第三方接口最近一次探活结果（需手工执行）
USE csgo_trading;

CREATE TABLE IF NOT EXISTS third_party_api_status (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    code VARCHAR(64) NOT NULL COMMENT '接口编码，与配置 probes.code 一致',
    name VARCHAR(100) NOT NULL COMMENT '展示名称',
    target_url VARCHAR(500) NOT NULL COMMENT '探活地址',
    status VARCHAR(20) NOT NULL COMMENT '状态 UP可用 DOWN不可用 UNKNOWN尚未探活',
    enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '1开启探活 0关闭',
    latency_ms BIGINT COMMENT '最近一次耗时，毫秒',
    message VARCHAR(500) COMMENT '最近一次说明',
    checked_at DATETIME COMMENT '最近探查时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_third_party_api_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方接口探活状态';
