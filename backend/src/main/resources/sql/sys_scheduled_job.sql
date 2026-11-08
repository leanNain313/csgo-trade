USE csgo_trading;

CREATE TABLE IF NOT EXISTS sys_scheduled_job (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    job_id VARCHAR(64) NOT NULL COMMENT '任务标识，调度与接口使用',
    job_name VARCHAR(100) NOT NULL COMMENT '任务名称',
    description VARCHAR(500) COMMENT '任务说明',
    handler VARCHAR(64) NOT NULL COMMENT '任务类型编码，与执行代码一一对应',
    cron VARCHAR(64) NOT NULL COMMENT 'Cron 表达式',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用 1启用 0停用',
    last_run_at DATETIME COMMENT '最近执行时间',
    last_run_status VARCHAR(20) COMMENT '最近执行状态 SUCCESS/FAIL',
    last_run_message VARCHAR(2000) COMMENT '最近执行结果',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_job_id (job_id),
    UNIQUE KEY uk_handler (handler),
    INDEX idx_enabled (enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='定时任务配置';

INSERT IGNORE INTO sys_scheduled_job (job_id, job_name, description, handler, cron, enabled) VALUES
('dailyProfitSnapshot', '每日盈亏汇总', '汇总卖出盈亏写入 Redis，供盈亏日历展示', 'dailyProfitSnapshot', '0 0 0 * * ?', 1),
('catalogCacheWarmup', '目录缓存预热', '将分类树与全量饰品目录加载到 Redis', 'catalogCacheWarmup', '0 0 1 * * ?', 1),
('unrealizedPnlSample', '库存浮盈采样', '每30分钟查询市价并记录当日库存浮盈高低点', 'unrealizedPnlSample', '0 0/30 * * * ?', 1),
('unrealizedPnlSettle', '库存浮盈日结', '每日0点结算昨日库存浮盈', 'unrealizedPnlSettle', '0 0 0 * * ?', 1),
('broadMarketCollect', '大盘差量采集', '每30分钟差量采集 SteamDT 成交额快照、SteamDT 大盘 K 线与 CSQAQ 大盘 K 线（仅入库热窗口）', 'broadMarketCollect', '0 0/30 * * * ?', 1),
('broadMarketWeeklySync', '大盘周差量同步', '每周日差量同步大盘数据，用于补漏', 'broadMarketWeeklySync', '0 0 3 ? * SUN', 1),
('broadMarketMonthlyFull', '大盘月全量同步', '每月1日全量同步 CSQAQ 与 SteamDT 大盘 K 线历史', 'broadMarketMonthlyFull', '0 0 4 1 * ?', 1),
('thirdPartyApiProbe', '第三方接口探活', '每小时探查 CSQAQ、SteamDT 与爬取服务是否可用', 'thirdPartyApiProbe', '0 0 * * * ?', 1),
('monitorPriceRefresh', '监控饰品市价刷新', '每两分钟刷新饰品监控表中的市场价格，写入与库存共用的 10 分钟缓存', 'monitorPriceRefresh', '0 0/2 * * * ?', 1),
('itemKlineDeltaHour', '关注饰品时K差量', '每30分钟把平台已关注饰品的时K差量抓取入队，由爬取服务拉取后入库', 'itemKlineDeltaHour', '0 0/30 * * * ?', 1),
('itemKlineDelta4Hour', '关注饰品4小时K差量', '每30分钟用已入库时K，按近2天窗口聚合平台已关注饰品的4小时K', 'itemKlineDelta4Hour', '0 5/30 * * * ?', 1),
('itemKlineDeltaDay', '关注饰品日K差量', '每30分钟用已入库时K，按近3天窗口聚合平台已关注饰品的日K', 'itemKlineDeltaDay', '0 10/30 * * * ?', 1),
('itemKlineDeltaWeek', '关注饰品周K差量', '每30分钟用已入库时K，按近3周窗口聚合平台已关注饰品的周K', 'itemKlineDeltaWeek', '0 15/30 * * * ?', 1),
('inventoryPriceChange', '库存饰品涨跌采样', '按任务周期采样持仓库存市价，并与上一轮快照比较涨跌，默认每小时', 'inventoryPriceChange', '0 0 * * * ?', 1);

SET @handler_uk := (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'sys_scheduled_job' AND index_name = 'uk_handler'
);
SET @handler_uk_sql := IF(@handler_uk = 0,
    'ALTER TABLE sys_scheduled_job ADD UNIQUE KEY uk_handler (handler)',
    'SELECT 1');
PREPARE handler_uk_stmt FROM @handler_uk_sql;
EXECUTE handler_uk_stmt;
DEALLOCATE PREPARE handler_uk_stmt;
