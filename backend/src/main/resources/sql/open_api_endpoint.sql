-- 开放平台接口表。执行前请先 USE csgo_trading;
-- path 是开放接口的唯一标识，与对外路径一致，例如 /api/open/broad-market/kline。
-- 应用启动时会按代码内置目录补齐缺失路径，不覆盖已有行的开放状态、限流和文档。

CREATE TABLE IF NOT EXISTS open_api_endpoint (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    path VARCHAR(200) NOT NULL COMMENT '开放接口唯一路径',
    http_method VARCHAR(16) NOT NULL COMMENT 'HTTP 方法，文档展示用',
    name VARCHAR(64) NOT NULL COMMENT '接口名称，调用日志沿用该名称',
    summary VARCHAR(500) NOT NULL COMMENT '一句话说明',
    description TEXT NULL COMMENT '接口说明',
    param_doc TEXT NULL COMMENT '请求参数文档，JSON 数组',
    response_doc TEXT NULL COMMENT '响应说明',
    status VARCHAR(16) NOT NULL COMMENT 'OPEN 开放 / CLOSED 关闭',
    rate_limit_per_minute INT NOT NULL COMMENT '每个令牌每分钟可调用次数',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '文档与列表排序，小的在前',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_open_api_endpoint_path (path)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开放平台接口';
