CREATE DATABASE IF NOT EXISTS csgo_trading DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE csgo_trading;

-- 饰品类型表
CREATE TABLE IF NOT EXISTS item_type (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    type_name VARCHAR(50) NOT NULL COMMENT '类型名称',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_type_name (type_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='饰品类型表';

-- 饰品表
CREATE TABLE IF NOT EXISTS item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    item_name VARCHAR(200) NOT NULL COMMENT '饰品名称',
    item_type_id BIGINT NOT NULL COMMENT '饰品类型ID',
    counter_type VARCHAR(20) NOT NULL COMMENT '计数类型',
    wear_level VARCHAR(20) NOT NULL COMMENT '磨损程度',
    is_sold TINYINT DEFAULT 0 COMMENT '是否已售出 0-未售出 1-已售出',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_item_type_id (item_type_id),
    INDEX idx_is_sold (is_sold),
    FOREIGN KEY (item_type_id) REFERENCES item_type(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='饰品表';

-- 交易记录表
CREATE TABLE IF NOT EXISTS transaction_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    item_id BIGINT NOT NULL COMMENT '饰品ID',
    transaction_type VARCHAR(10) NOT NULL COMMENT '交易类型 BUY-购入 SELL-卖出',
    price DECIMAL(10,2) NOT NULL COMMENT '交易价格',
    transaction_time DATETIME NOT NULL COMMENT '交易时间',
    platform_fee_rate DECIMAL(5,2) COMMENT '平台服务费率',
    profit DECIMAL(10,2) COMMENT '盈亏金额',
    profit_rate DECIMAL(10,2) COMMENT '盈利百分比',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_item_id (item_id),
    INDEX idx_transaction_type (transaction_type),
    INDEX idx_transaction_time (transaction_time),
    FOREIGN KEY (item_id) REFERENCES item(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交易记录表';

-- 用户表
CREATE TABLE IF NOT EXISTS user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    username VARCHAR(50) NOT NULL COMMENT '用户名',
    password VARCHAR(100) NOT NULL COMMENT '密码',
    email VARCHAR(100) COMMENT '邮箱',
    role VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '角色 USER-普通用户 ADMIN-管理员',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 修改饰品表，添加用户ID
ALTER TABLE item ADD COLUMN user_id BIGINT COMMENT '用户ID' AFTER id;
ALTER TABLE item ADD INDEX idx_user_id (user_id);

-- 初始化饰品类型数据
INSERT INTO item_type (type_name) VALUES 
('M4A4'),
('AK-47'),
('M4A1'),
('匕首'),
('手套');

-- 操作日志表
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

-- 任务中心任务表
CREATE TABLE IF NOT EXISTS sys_job_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    task_type VARCHAR(20) NOT NULL COMMENT '任务类型 MANUAL手动 SCHEDULED定时 QUEUE队列',
    task_name VARCHAR(100) NOT NULL COMMENT '任务名称',
    task_key VARCHAR(100) COMMENT '任务标识，定时任务为 jobId，队列任务为策略枚举名',
    status VARCHAR(20) NOT NULL COMMENT '状态 PENDING待执行 RUNNING执行中 SUCCESS已完成 FAIL失败',
    content TEXT COMMENT '任务内容，params JSON',
    description VARCHAR(500) COMMENT '任务描述',
    cost_ms BIGINT COMMENT '执行耗时，毫秒',
    error_msg VARCHAR(2000) COMMENT '失败原因',
    trigger_type VARCHAR(20) COMMENT '触发来源 MANUAL/SCHEDULED/QUEUE',
    request_id VARCHAR(64) COMMENT '请求追踪 ID',
    creator VARCHAR(50) COMMENT '创建人',
    start_time DATETIME COMMENT '开始执行时间',
    end_time DATETIME COMMENT '结束时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_status (status),
    INDEX idx_task_type (task_type),
    INDEX idx_create_time (create_time),
    INDEX idx_request_id (request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务中心任务表';

-- 第三方接口探活状态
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
