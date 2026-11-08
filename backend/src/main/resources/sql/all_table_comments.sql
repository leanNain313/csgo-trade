-- ============================================================
-- csgo_trading 全库表注释 + 字段注释汇总脚本
-- 执行前：USE csgo_trading;
-- 说明：仅更新 COMMENT，不改业务数据；字段 MODIFY 需与现网类型一致
-- 覆盖表：user / item_type / item / transaction_record / operation_log /
--         item_category / market_item / inventory_unrealized_daily /
--         broad_market_sync_log / broad_market_kline /
--         broad_market_stat_snapshot / broad_market_daily_turnover
-- ============================================================

USE csgo_trading;
SET NAMES utf8mb4;

-- ========== 1. user 系统用户表 ==========
ALTER TABLE `user` COMMENT = '系统用户表';
ALTER TABLE `user`
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN username VARCHAR(50) NOT NULL COMMENT '登录用户名（系统内唯一）',
    MODIFY COLUMN password VARCHAR(100) NOT NULL COMMENT '登录密码（BCrypt 加密存储）',
    MODIFY COLUMN email VARCHAR(100) NULL COMMENT '注册邮箱（验证码注册/找回密码）',
    MODIFY COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '角色：USER-普通用户 ADMIN-管理员',
    MODIFY COLUMN status TINYINT NOT NULL DEFAULT 1 COMMENT '账号状态：1-启用 0-禁用',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== 2. item_type 旧版饰品类型表 ==========
ALTER TABLE item_type COMMENT = '饰品类型表（旧版扁平分类，兼容历史数据）';
ALTER TABLE item_type
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN type_name VARCHAR(50) NOT NULL COMMENT '类型名称（如AK-47、手套）',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== 3. item 用户饰品库存表 ==========
ALTER TABLE item COMMENT = '用户饰品表（库存与交易关联的核心表）';
ALTER TABLE item
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN user_id BIGINT NULL COMMENT '所属用户ID，关联user.id',
    MODIFY COLUMN item_name VARCHAR(200) NOT NULL COMMENT '饰品中文名称',
    MODIFY COLUMN good_id INT NULL COMMENT 'CSQAQ平台饰品ID，关联market_item.good_id',
    MODIFY COLUMN market_hash_name VARCHAR(300) NULL COMMENT 'Steam市场Hash名称，用于查询第三方实时价格',
    MODIFY COLUMN item_type_id BIGINT NOT NULL COMMENT '旧版饰品类型ID，关联item_type.id',
    MODIFY COLUMN category_l2_id BIGINT NULL COMMENT '二级分类ID，关联item_category.id',
    MODIFY COLUMN counter_type VARCHAR(20) NOT NULL COMMENT '计数类型：普通/StatTrak',
    MODIFY COLUMN wear_level VARCHAR(20) NOT NULL COMMENT '磨损程度',
    MODIFY COLUMN is_sold TINYINT DEFAULT 0 COMMENT '是否已售出：0-未售出 1-已售出',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（购入时间）',
    MODIFY COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== 4. transaction_record 交易记录表 ==========
ALTER TABLE transaction_record COMMENT = '饰品交易记录表（购入和卖出流水）';
ALTER TABLE transaction_record
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN item_id BIGINT NOT NULL COMMENT '关联饰品ID，对应item.id',
    MODIFY COLUMN transaction_type VARCHAR(10) NOT NULL COMMENT '交易类型：BUY-购入 SELL-卖出',
    MODIFY COLUMN price DECIMAL(10,2) NOT NULL COMMENT '交易价格（元）',
    MODIFY COLUMN transaction_time DATETIME NOT NULL COMMENT '交易时间',
    MODIFY COLUMN platform_fee_rate DECIMAL(5,2) NULL COMMENT '平台服务费率（百分比，卖出时填写）',
    MODIFY COLUMN profit DECIMAL(10,2) NULL COMMENT '盈亏金额（元，卖出时计算）',
    MODIFY COLUMN profit_rate DECIMAL(10,2) NULL COMMENT '盈利百分比（卖出时计算）',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== 5. operation_log 操作日志表 ==========
ALTER TABLE operation_log COMMENT = '系统操作日志表（AOP自动记录）';
ALTER TABLE operation_log
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN user_id BIGINT NULL COMMENT '操作用户ID',
    MODIFY COLUMN username VARCHAR(50) NULL COMMENT '操作用户名',
    MODIFY COLUMN operation VARCHAR(50) NOT NULL COMMENT '操作类型描述',
    MODIFY COLUMN method VARCHAR(200) NULL COMMENT '后端方法名',
    MODIFY COLUMN params TEXT NULL COMMENT '请求参数JSON',
    MODIFY COLUMN result TEXT NULL COMMENT '返回结果JSON',
    MODIFY COLUMN ip VARCHAR(50) NULL COMMENT '客户端IP地址',
    MODIFY COLUMN ip_country VARCHAR(50) NULL COMMENT 'IP归属国家',
    MODIFY COLUMN ip_region VARCHAR(50) NULL COMMENT 'IP归属省份/地区',
    MODIFY COLUMN ip_city VARCHAR(50) NULL COMMENT 'IP归属城市',
    MODIFY COLUMN ip_isp VARCHAR(100) NULL COMMENT 'IP所属运营商',
    MODIFY COLUMN ip_location VARCHAR(200) NULL COMMENT '归属地摘要（如：福建省宁德市 移动）',
    MODIFY COLUMN status VARCHAR(20) NULL COMMENT '执行状态：SUCCESS-成功 FAIL-失败',
    MODIFY COLUMN error_msg TEXT NULL COMMENT '错误信息',
    MODIFY COLUMN execution_time BIGINT NULL COMMENT '执行耗时（毫秒）',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间';

-- ========== 6. item_category 饰品分类表 ==========
ALTER TABLE item_category COMMENT = '饰品分类表（一二级分类树）';
ALTER TABLE item_category
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN parent_id BIGINT NULL COMMENT '父分类ID，一级分类为NULL',
    MODIFY COLUMN level TINYINT NOT NULL COMMENT '分类层级：1-一级分类 2-二级分类',
    MODIFY COLUMN category_name VARCHAR(100) NOT NULL COMMENT '分类名称',
    MODIFY COLUMN legacy_item_type_id BIGINT NULL COMMENT '关联旧版item_type表ID，兼容历史数据',
    MODIFY COLUMN sort_order INT DEFAULT 0 COMMENT '排序序号，数值越小越靠前',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== 7. market_item CSQAQ饰品目录表 ==========
ALTER TABLE market_item COMMENT = 'CSQAQ饰品目录表（全量饰品基础数据）';
ALTER TABLE market_item
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '系统内部目录ID（本系统主键）',
    MODIFY COLUMN good_id INT NOT NULL COMMENT 'CSQAQ第三方平台饰品ID',
    MODIFY COLUMN name VARCHAR(300) NOT NULL COMMENT '饰品中文名称',
    MODIFY COLUMN market_hash_name VARCHAR(300) NOT NULL COMMENT 'Steam市场Hash名称（对接CSQAQ价格接口）',
    MODIFY COLUMN image_url VARCHAR(500) NULL COMMENT '饰品图片URL（CSQAQ goods_info.img）',
    MODIFY COLUMN category_l1_id BIGINT NULL COMMENT '一级分类ID，关联item_category.id',
    MODIFY COLUMN category_l2_id BIGINT NULL COMMENT '二级分类ID，关联item_category.id',
    MODIFY COLUMN wear_level VARCHAR(20) NULL COMMENT '磨损程度：崭新出厂/略有磨损/久经沙场/破损不堪/战痕累累',
    MODIFY COLUMN is_stattrak TINYINT DEFAULT 0 COMMENT '是否StatTrak暗金：0-否 1-是',
    MODIFY COLUMN is_souvenir TINYINT DEFAULT 0 COMMENT '是否纪念品：0-否 1-是',
    MODIFY COLUMN status TINYINT DEFAULT 1 COMMENT '状态：1-启用 0-停用',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== 8. inventory_unrealized_daily 库存每日浮盈 ==========
ALTER TABLE inventory_unrealized_daily COMMENT = '库存每日浮盈记录（采样与日结）';
ALTER TABLE inventory_unrealized_daily
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN user_id BIGINT NOT NULL COMMENT '用户ID，关联user.id',
    MODIFY COLUMN stat_date DATE NOT NULL COMMENT '统计日期',
    MODIFY COLUMN closing_pnl DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '当日结算浮盈（元）',
    MODIFY COLUMN max_pnl DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '当日最高浮盈（元）',
    MODIFY COLUMN min_pnl DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '当日最低浮盈（元）',
    MODIFY COLUMN last_pnl DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '最近一次采样浮盈（元）',
    MODIFY COLUMN sample_count INT NOT NULL DEFAULT 0 COMMENT '采样次数',
    MODIFY COLUMN settled TINYINT NOT NULL DEFAULT 0 COMMENT '是否已结算：0-否 1-是',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== 9. broad_market_sync_log 大盘同步日志 ==========
ALTER TABLE broad_market_sync_log COMMENT = '大盘外部数据同步日志';
ALTER TABLE broad_market_sync_log
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN source VARCHAR(32) NOT NULL COMMENT '数据源：STEAMDT_WEB / CSQAQ',
    MODIFY COLUMN dataset VARCHAR(32) NOT NULL COMMENT '数据集：SUMMARY / KLINE',
    MODIFY COLUMN period VARCHAR(16) NULL COMMENT 'K线周期：1hour/4hour/1day/7day，SUMMARY为空',
    MODIFY COLUMN request_url VARCHAR(1000) NOT NULL COMMENT '请求URL',
    MODIFY COLUMN request_params VARCHAR(1000) NULL COMMENT '请求参数摘要',
    MODIFY COLUMN requested_at DATETIME(3) NOT NULL COMMENT '请求开始时间',
    MODIFY COLUMN finished_at DATETIME(3) NULL COMMENT '请求结束时间',
    MODIFY COLUMN http_status INT NULL COMMENT 'HTTP状态码',
    MODIFY COLUMN success TINYINT NOT NULL DEFAULT 0 COMMENT '是否成功：1成功 0失败',
    MODIFY COLUMN error_code VARCHAR(64) NULL COMMENT '错误码',
    MODIFY COLUMN error_message VARCHAR(1000) NULL COMMENT '错误信息',
    MODIFY COLUMN payload_hash CHAR(64) NULL COMMENT '响应体SHA-256摘要',
    MODIFY COLUMN payload_json JSON NULL COMMENT '原始响应JSON（全量且hash变化时写入）',
    MODIFY COLUMN row_count INT NULL COMMENT '实际写入/影响行数',
    MODIFY COLUMN create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间';

-- ========== 10. broad_market_kline 大盘K线 ==========
ALTER TABLE broad_market_kline COMMENT = '大盘指数K线（逐点存储，支持差量/全量upsert）';
ALTER TABLE broad_market_kline
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN source VARCHAR(32) NOT NULL COMMENT '数据源，固定CSQAQ',
    MODIFY COLUMN index_id BIGINT NOT NULL COMMENT '大盘指数ID',
    MODIFY COLUMN period VARCHAR(16) NOT NULL COMMENT 'K线周期：1hour/4hour/1day/7day',
    MODIFY COLUMN point_time_ms BIGINT NOT NULL COMMENT 'K线点时间戳（毫秒）',
    MODIFY COLUMN open_price DECIMAL(18,6) NOT NULL COMMENT '开盘价',
    MODIFY COLUMN close_price DECIMAL(18,6) NOT NULL COMMENT '收盘价',
    MODIFY COLUMN high_price DECIMAL(18,6) NOT NULL COMMENT '最高价',
    MODIFY COLUMN low_price DECIMAL(18,6) NOT NULL COMMENT '最低价',
    MODIFY COLUMN volume BIGINT NULL COMMENT '成交量',
    MODIFY COLUMN sync_log_id BIGINT NULL COMMENT '关联同步日志ID',
    MODIFY COLUMN create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    MODIFY COLUMN update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间';

-- ========== 11. broad_market_stat_snapshot 大盘统计快照 ==========
ALTER TABLE broad_market_stat_snapshot COMMENT = '大盘统计快照（SteamDT网页统计）';
ALTER TABLE broad_market_stat_snapshot
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN source VARCHAR(32) NOT NULL COMMENT '数据源，固定STEAMDT_WEB',
    MODIFY COLUMN stat_date DATE NOT NULL COMMENT '统计日期（业务日）',
    MODIFY COLUMN observed_at DATETIME(3) NOT NULL COMMENT '本地观测时间',
    MODIFY COLUMN upstream_update_time BIGINT NULL COMMENT '上游更新时间戳',
    MODIFY COLUMN broad_market_index DECIMAL(18,6) NULL COMMENT '大盘指数',
    MODIFY COLUMN diff_yesterday DECIMAL(18,6) NULL COMMENT '较昨日涨跌点数',
    MODIFY COLUMN diff_yesterday_ratio DECIMAL(12,6) NULL COMMENT '较昨日涨跌幅',
    MODIFY COLUMN today_turnover DECIMAL(18,2) NULL COMMENT '今日成交额',
    MODIFY COLUMN today_trade_num BIGINT NULL COMMENT '今日成交数量',
    MODIFY COLUMN today_add_num BIGINT NULL COMMENT '今日新增数量',
    MODIFY COLUMN today_add_valuation DECIMAL(18,2) NULL COMMENT '今日新增估值',
    MODIFY COLUMN today_trade_amount_ratio DECIMAL(12,6) NULL COMMENT '今日成交额占比/变化率',
    MODIFY COLUMN today_trade_volume_ratio DECIMAL(12,6) NULL COMMENT '今日成交量占比/变化率',
    MODIFY COLUMN today_add_num_ratio DECIMAL(12,6) NULL COMMENT '今日新增数量占比/变化率',
    MODIFY COLUMN today_add_amount_ratio DECIMAL(12,6) NULL COMMENT '今日新增金额占比/变化率',
    MODIFY COLUMN survive_num BIGINT NULL COMMENT '存活/在市数量',
    MODIFY COLUMN holders_num BIGINT NULL COMMENT '持有人数',
    MODIFY COLUMN rise_fall_type VARCHAR(16) NULL COMMENT '涨跌类型',
    MODIFY COLUMN rise_fall_days INT NULL COMMENT '连续涨跌天数',
    MODIFY COLUMN performance_score INT NULL COMMENT '成交表现评分',
    MODIFY COLUMN raw_sync_log_id BIGINT NULL COMMENT '关联同步日志ID',
    MODIFY COLUMN create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间';

-- ========== 12. broad_market_daily_turnover 大盘每日成交额 ==========
ALTER TABLE broad_market_daily_turnover COMMENT = '大盘每日成交额汇总';
ALTER TABLE broad_market_daily_turnover
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN source VARCHAR(32) NOT NULL COMMENT '数据源，固定STEAMDT_WEB',
    MODIFY COLUMN stat_date DATE NOT NULL COMMENT '统计日期',
    MODIFY COLUMN latest_turnover DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '当日最新成交额',
    MODIFY COLUMN first_turnover DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '当日首次观测成交额',
    MODIFY COLUMN turnover_delta DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '当日成交额增量（latest-first）',
    MODIFY COLUMN latest_trade_num BIGINT NULL COMMENT '最新成交数量',
    MODIFY COLUMN latest_add_num BIGINT NULL COMMENT '最新新增数量',
    MODIFY COLUMN latest_add_valuation DECIMAL(18,2) NULL COMMENT '最新新增估值',
    MODIFY COLUMN first_observed_at DATETIME(3) NOT NULL COMMENT '当日首次观测时间',
    MODIFY COLUMN last_observed_at DATETIME(3) NOT NULL COMMENT '当日最近观测时间',
    MODIFY COLUMN snapshot_count INT NOT NULL DEFAULT 0 COMMENT '当日快照次数',
    MODIFY COLUMN create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    MODIFY COLUMN update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间';
