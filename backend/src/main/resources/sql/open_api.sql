-- 开放平台：令牌、按令牌 IP 白名单、调用审计。执行前请先 USE csgo_trading;
-- 调用日志不保存接口返回结果。

CREATE TABLE IF NOT EXISTS open_api_token (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    name VARCHAR(64) NOT NULL COMMENT '调用方名称',
    token_hash CHAR(64) NOT NULL COMMENT '令牌 SHA-256，不保存明文',
    token_prefix VARCHAR(16) NOT NULL COMMENT '明文令牌前 8 位，仅用于界面辨认',
    status VARCHAR(16) NOT NULL COMMENT 'ENABLED 启用 / DISABLED 停用',
    allow_all_ip TINYINT NOT NULL DEFAULT 0 COMMENT '1 不校验 IP，0 只允许白名单',
    remark VARCHAR(200) NULL COMMENT '备注',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_open_api_token_hash (token_hash),
    INDEX idx_open_api_token_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开放平台访问令牌';

CREATE TABLE IF NOT EXISTS open_api_ip_whitelist (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    token_id BIGINT NOT NULL COMMENT '令牌 ID',
    ip VARCHAR(64) NOT NULL COMMENT '允许调用的客户端 IP',
    remark VARCHAR(200) NULL COMMENT '备注',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_open_api_ip (token_id, ip),
    INDEX idx_open_api_ip_token (token_id),
    CONSTRAINT fk_open_api_ip_token FOREIGN KEY (token_id) REFERENCES open_api_token (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开放平台令牌 IP 白名单';

CREATE TABLE IF NOT EXISTS open_api_call_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    token_id BIGINT NULL COMMENT '令牌 ID，鉴权失败时为空',
    token_name VARCHAR(64) NULL COMMENT '调用时的令牌名称',
    ip VARCHAR(64) NOT NULL COMMENT '请求 IP',
    api_name VARCHAR(64) NOT NULL COMMENT '接口名称',
    route VARCHAR(200) NOT NULL COMMENT '请求路径',
    params VARCHAR(2000) NULL COMMENT '请求参数，不含请求头',
    http_status INT NOT NULL COMMENT 'HTTP 状态码',
    status VARCHAR(16) NOT NULL COMMENT 'SUCCESS / FAIL',
    error_msg VARCHAR(500) NULL COMMENT '失败原因，不是响应体',
    cost_ms BIGINT NOT NULL COMMENT '接口响应耗时，毫秒',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '请求进入时间',
    INDEX idx_open_api_call_time (create_time),
    INDEX idx_open_api_call_token (token_id),
    INDEX idx_open_api_call_api (api_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开放平台请求调用日志';
