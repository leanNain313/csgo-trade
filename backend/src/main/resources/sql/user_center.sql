USE csgo_trading;

CREATE TABLE IF NOT EXISTS user_principal (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    principal DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '当前本金，加减后的原始本金',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户本金账户';

CREATE TABLE IF NOT EXISTS user_principal_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    change_type VARCHAR(10) NOT NULL COMMENT 'ADD增加 SUB减少',
    amount DECIMAL(14,2) NOT NULL COMMENT '变动金额，始终为正',
    principal_after DECIMAL(14,2) NOT NULL COMMENT '变动后本金',
    remark VARCHAR(200) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_user_time (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户本金变动流水';

CREATE TABLE IF NOT EXISTS inventory_price_snapshot (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    batch_no VARCHAR(32) NOT NULL COMMENT '同一次采样批次号',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    good_id INT NOT NULL COMMENT '目录饰品ID',
    item_name VARCHAR(200) NOT NULL COMMENT '饰品名称',
    price DECIMAL(14,2) NOT NULL COMMENT '本次采样单价',
    prev_price DECIMAL(14,2) COMMENT '上一轮采样单价',
    change_amount DECIMAL(14,2) COMMENT '涨跌额，本次减上一轮',
    change_rate DECIMAL(10,4) COMMENT '涨跌幅百分比，1.25表示上涨1.25%',
    snapshot_time DATETIME NOT NULL COMMENT '本次采样时间',
    prev_snapshot_time DATETIME COMMENT '上一轮采样时间',
    interval_minutes INT NOT NULL COMMENT '采样时任务配置的周期分钟数',
    actual_minutes INT COMMENT '与上一轮的实际间隔分钟',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_user_time (user_id, snapshot_time),
    INDEX idx_user_batch (user_id, batch_no),
    INDEX idx_user_good_time (user_id, good_id, snapshot_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存饰品市价采样，用于个人中心涨跌列表';
