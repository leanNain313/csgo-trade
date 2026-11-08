USE csgo_trading;
SET NAMES utf8mb4;

-- 数据库结构同步脚本（含表注释与字段注释）
-- 适用于 Navicat 手动执行或服务器自动同步

-- ============================================================
-- 1. 新建表（若不存在）+ 表注释
-- ============================================================

CREATE TABLE IF NOT EXISTS item_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    parent_id BIGINT NULL COMMENT '父分类ID，一级分类为NULL',
    level TINYINT NOT NULL COMMENT '分类层级：1-一级分类 2-二级分类',
    category_name VARCHAR(100) NOT NULL COMMENT '分类名称',
    legacy_item_type_id BIGINT NULL COMMENT '关联旧版item_type表ID，用于兼容历史数据',
    sort_order INT DEFAULT 0 COMMENT '排序序号，数值越小越靠前',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_parent_id (parent_id),
    INDEX idx_level (level),
    INDEX idx_legacy_item_type_id (legacy_item_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='饰品分类表（一二级分类树）';

CREATE TABLE IF NOT EXISTS market_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '系统内部目录ID（本系统主键）',
    good_id INT NOT NULL COMMENT 'CSQAQ第三方平台饰品ID',
    name VARCHAR(300) NOT NULL COMMENT '饰品中文名称',
    market_hash_name VARCHAR(300) NOT NULL COMMENT 'Steam市场Hash名称（英文，用于对接CSQAQ价格接口）',
    image_url VARCHAR(500) NULL COMMENT '饰品图片URL（CSQAQ详情接口 goods_info.img）',
    category_l1_id BIGINT NULL COMMENT '一级分类ID，关联item_category.id',
    category_l2_id BIGINT NULL COMMENT '二级分类ID，关联item_category.id',
    wear_level VARCHAR(20) NULL COMMENT '磨损程度：崭新出厂/略有磨损/久经沙场/破损不堪/战痕累累',
    is_stattrak TINYINT DEFAULT 0 COMMENT '是否StatTrak暗金：0-否 1-是',
    is_souvenir TINYINT DEFAULT 0 COMMENT '是否纪念品：0-否 1-是',
    status TINYINT DEFAULT 1 COMMENT '状态：1-启用 0-停用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_good_id (good_id),
    INDEX idx_name (name(191)),
    INDEX idx_market_hash_name (market_hash_name(191)),
    INDEX idx_category_l2 (category_l2_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='CSQAQ饰品目录表（全量饰品基础数据）';

-- ============================================================
-- 2. item 表扩展字段（忽略已存在错误）
-- ============================================================

-- market_item.image_url
SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA='csgo_trading' AND TABLE_NAME='market_item' AND COLUMN_NAME='image_url');
SET @sql := IF(@exist=0,
    'ALTER TABLE market_item ADD COLUMN image_url VARCHAR(500) NULL COMMENT ''饰品图片URL（CSQAQ详情接口 goods_info.img）'' AFTER market_hash_name',
    'ALTER TABLE market_item MODIFY COLUMN image_url VARCHAR(500) NULL COMMENT ''饰品图片URL（CSQAQ详情接口 goods_info.img）''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- good_id
SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA='csgo_trading' AND TABLE_NAME='item' AND COLUMN_NAME='good_id');
SET @sql := IF(@exist=0,
    'ALTER TABLE item ADD COLUMN good_id INT NULL COMMENT ''CSQAQ第三方平台饰品ID，关联market_item.good_id'' AFTER item_name',
    'ALTER TABLE item MODIFY COLUMN good_id INT NULL COMMENT ''CSQAQ第三方平台饰品ID，关联market_item.good_id''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- market_hash_name
SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA='csgo_trading' AND TABLE_NAME='item' AND COLUMN_NAME='market_hash_name');
SET @sql := IF(@exist=0,
    'ALTER TABLE item ADD COLUMN market_hash_name VARCHAR(300) NULL COMMENT ''Steam市场Hash名称，用于查询第三方实时价格'' AFTER good_id',
    'ALTER TABLE item MODIFY COLUMN market_hash_name VARCHAR(300) NULL COMMENT ''Steam市场Hash名称，用于查询第三方实时价格''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- category_l2_id
SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA='csgo_trading' AND TABLE_NAME='item' AND COLUMN_NAME='category_l2_id');
SET @sql := IF(@exist=0,
    'ALTER TABLE item ADD COLUMN category_l2_id BIGINT NULL COMMENT ''二级分类ID，关联item_category.id'' AFTER item_type_id',
    'ALTER TABLE item MODIFY COLUMN category_l2_id BIGINT NULL COMMENT ''二级分类ID，关联item_category.id''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ============================================================
-- 3. 更新所有已有表的表注释 + 字段注释
-- ============================================================

-- user 用户表
ALTER TABLE user COMMENT='系统用户表';
ALTER TABLE user
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN username VARCHAR(50) NOT NULL COMMENT '登录用户名',
    MODIFY COLUMN password VARCHAR(100) NOT NULL COMMENT '登录密码（MD5加密存储）',
    MODIFY COLUMN email VARCHAR(100) NULL COMMENT '注册邮箱（用于验证码注册和找回密码）',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- item_type 旧版饰品类型表
ALTER TABLE item_type COMMENT='饰品类型表（旧版扁平分类，保留兼容历史数据）';
ALTER TABLE item_type
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN type_name VARCHAR(50) NOT NULL COMMENT '类型名称（如AK-47、手套）',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- item 用户饰品库存表
ALTER TABLE item COMMENT='用户饰品表（库存与交易关联的核心表）';
ALTER TABLE item
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN user_id BIGINT NULL COMMENT '所属用户ID',
    MODIFY COLUMN item_name VARCHAR(200) NOT NULL COMMENT '饰品中文名称',
    MODIFY COLUMN good_id INT NULL COMMENT 'CSQAQ第三方平台饰品ID，关联market_item.good_id',
    MODIFY COLUMN market_hash_name VARCHAR(300) NULL COMMENT 'Steam市场Hash名称，用于查询第三方实时价格',
    MODIFY COLUMN item_type_id BIGINT NOT NULL COMMENT '旧版饰品类型ID，关联item_type.id',
    MODIFY COLUMN category_l2_id BIGINT NULL COMMENT '二级分类ID，关联item_category.id',
    MODIFY COLUMN counter_type VARCHAR(20) NOT NULL COMMENT '计数类型：普通/StatTrak',
    MODIFY COLUMN wear_level VARCHAR(20) NOT NULL COMMENT '磨损程度',
    MODIFY COLUMN is_sold TINYINT DEFAULT 0 COMMENT '是否已售出：0-未售出 1-已售出',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- transaction_record 交易记录表
ALTER TABLE transaction_record COMMENT='饰品交易记录表（购入和卖出记录）';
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

-- operation_log 操作日志表
ALTER TABLE operation_log COMMENT='系统操作日志表（AOP自动记录）';
ALTER TABLE operation_log
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN user_id BIGINT NULL COMMENT '操作用户ID',
    MODIFY COLUMN username VARCHAR(50) NULL COMMENT '操作用户名',
    MODIFY COLUMN operation VARCHAR(50) NOT NULL COMMENT '操作类型描述',
    MODIFY COLUMN method VARCHAR(200) NULL COMMENT '后端方法名',
    MODIFY COLUMN params TEXT NULL COMMENT '请求参数JSON',
    MODIFY COLUMN result TEXT NULL COMMENT '返回结果JSON',
    MODIFY COLUMN ip VARCHAR(50) NULL COMMENT '客户端IP地址',
    MODIFY COLUMN status VARCHAR(20) NULL COMMENT '执行状态：SUCCESS-成功 FAIL-失败',
    MODIFY COLUMN error_msg TEXT NULL COMMENT '错误信息',
    MODIFY COLUMN execution_time BIGINT NULL COMMENT '执行耗时（毫秒）',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间';

-- item_category 饰品分类表（更新注释）
ALTER TABLE item_category COMMENT='饰品分类表（一二级分类树）';
ALTER TABLE item_category
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    MODIFY COLUMN parent_id BIGINT NULL COMMENT '父分类ID，一级分类为NULL',
    MODIFY COLUMN level TINYINT NOT NULL COMMENT '分类层级：1-一级分类 2-二级分类',
    MODIFY COLUMN category_name VARCHAR(100) NOT NULL COMMENT '分类名称',
    MODIFY COLUMN legacy_item_type_id BIGINT NULL COMMENT '关联旧版item_type表ID，用于兼容历史数据',
    MODIFY COLUMN sort_order INT DEFAULT 0 COMMENT '排序序号，数值越小越靠前',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- market_item CSQAQ饰品目录表（更新注释）
ALTER TABLE market_item COMMENT='CSQAQ饰品目录表（全量饰品基础数据）';
ALTER TABLE market_item
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '系统内部目录ID（本系统主键）',
    MODIFY COLUMN good_id INT NOT NULL COMMENT 'CSQAQ第三方平台饰品ID',
    MODIFY COLUMN name VARCHAR(300) NOT NULL COMMENT '饰品中文名称',
    MODIFY COLUMN market_hash_name VARCHAR(300) NOT NULL COMMENT 'Steam市场Hash名称（英文，用于对接CSQAQ价格接口）',
    MODIFY COLUMN image_url VARCHAR(500) NULL COMMENT '饰品图片URL（CSQAQ详情接口 goods_info.img）',
    MODIFY COLUMN category_l1_id BIGINT NULL COMMENT '一级分类ID，关联item_category.id',
    MODIFY COLUMN category_l2_id BIGINT NULL COMMENT '二级分类ID，关联item_category.id',
    MODIFY COLUMN wear_level VARCHAR(20) NULL COMMENT '磨损程度：崭新出厂/略有磨损/久经沙场/破损不堪/战痕累累',
    MODIFY COLUMN is_stattrak TINYINT DEFAULT 0 COMMENT '是否StatTrak暗金：0-否 1-是',
    MODIFY COLUMN is_souvenir TINYINT DEFAULT 0 COMMENT '是否纪念品：0-否 1-是',
    MODIFY COLUMN status TINYINT DEFAULT 1 COMMENT '状态：1-启用 0-停用',
    MODIFY COLUMN create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- ============================================================
-- 4. 移除 market_item.name 唯一约束（CSQAQ 源数据存在重复中文名）
-- ============================================================
SET @exist := (SELECT COUNT(*) FROM information_schema.statistics
    WHERE TABLE_SCHEMA = 'csgo_trading' AND TABLE_NAME = 'market_item' AND INDEX_NAME = 'uk_name');
SET @sql := IF(@exist > 0, 'ALTER TABLE market_item DROP INDEX uk_name', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @exist := (SELECT COUNT(*) FROM information_schema.statistics
    WHERE TABLE_SCHEMA = 'csgo_trading' AND TABLE_NAME = 'market_item' AND INDEX_NAME = 'idx_name');
SET @sql := IF(@exist = 0, 'ALTER TABLE market_item ADD INDEX idx_name (name(191))', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ============================================================
-- 5. 预置一级分类（若不存在）
-- ============================================================
INSERT IGNORE INTO item_category (id, parent_id, level, category_name, sort_order) VALUES
(1, NULL, 1, '步枪', 1),
(2, NULL, 1, '手枪', 2),
(3, NULL, 1, '冲锋枪', 3),
(4, NULL, 1, '狙击枪', 4),
(5, NULL, 1, '霰弹枪', 5),
(6, NULL, 1, '机枪', 6),
(7, NULL, 1, '匕首', 7),
(8, NULL, 1, '手套', 8),
(9, NULL, 1, '印花', 9),
(10, NULL, 1, '武器箱', 10),
(11, NULL, 1, '探员', 11),
(12, NULL, 1, '其他', 99);
