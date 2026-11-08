-- Flyway: V1__create_sys_job_task
-- 任务中心统一任务表。本仓库未启用 Flyway 自动迁移，上线时在 csgo_trading 库手工执行本脚本。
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
