USE csgo_trading;

-- 请使用 sync_schema_comments.sql 进行完整结构同步（含表/字段注释）
-- 本文件保留为快速参考

-- 饰品分类表
CREATE TABLE IF NOT EXISTS item_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    parent_id BIGINT NULL COMMENT '父分类ID，一级分类为NULL',
    level TINYINT NOT NULL COMMENT '分类层级：1-一级 2-二级',
    category_name VARCHAR(100) NOT NULL COMMENT '分类名称',
    legacy_item_type_id BIGINT NULL COMMENT '关联旧版item_type表ID',
    sort_order INT DEFAULT 0 COMMENT '排序序号',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_parent_id (parent_id),
    INDEX idx_level (level),
    INDEX idx_legacy_item_type_id (legacy_item_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='饰品分类表（一二级分类树）';

-- CSQAQ饰品目录表
CREATE TABLE IF NOT EXISTS market_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '系统内部目录ID（本系统主键）',
    good_id INT NOT NULL COMMENT 'CSQAQ第三方平台饰品ID',
    name VARCHAR(300) NOT NULL COMMENT '饰品中文名称',
    market_hash_name VARCHAR(300) NOT NULL COMMENT 'Steam市场Hash名称',
    image_url VARCHAR(500) NULL COMMENT '饰品图片URL（CSQAQ goods_info.img）',
    category_l1_id BIGINT NULL COMMENT '一级分类ID',
    category_l2_id BIGINT NULL COMMENT '二级分类ID',
    wear_level VARCHAR(20) NULL COMMENT '磨损程度',
    is_stattrak TINYINT DEFAULT 0 COMMENT '是否暗金：0-否 1-是',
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

INSERT IGNORE INTO item_category (id, parent_id, level, category_name, sort_order) VALUES
(1, NULL, 1, '步枪', 1),(2, NULL, 1, '手枪', 2),(3, NULL, 1, '冲锋枪', 3),
(4, NULL, 1, '狙击枪', 4),(5, NULL, 1, '霰弹枪', 5),(6, NULL, 1, '机枪', 6),
(7, NULL, 1, '匕首', 7),(8, NULL, 1, '手套', 8),(9, NULL, 1, '印花', 9),
(10, NULL, 1, '武器箱', 10),(11, NULL, 1, '探员', 11),(12, NULL, 1, '其他', 99);
