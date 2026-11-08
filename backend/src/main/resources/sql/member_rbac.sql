-- ============================================================
-- RBAC 权限模型 + 三档会员体系（FREE / PLUS / PRO）
-- 执行前请先 USE csgo_trading;
-- 本脚本可重复执行：建表用 IF NOT EXISTS，种子用 INSERT IGNORE / ON DUPLICATE KEY。
-- 注意：ALTER TABLE 加列在 MySQL 8.0 不支持 IF NOT EXISTS，若列已存在请忽略对应报错。
-- ============================================================

USE csgo_trading;
SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. RBAC：角色
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    role_code VARCHAR(32) NOT NULL COMMENT '角色编码，如 ADMIN、USER',
    role_name VARCHAR(64) NOT NULL COMMENT '角色名称',
    description VARCHAR(200) NULL COMMENT '角色说明',
    builtin TINYINT NOT NULL DEFAULT 0 COMMENT '1 内置角色，不允许删除',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1 启用，0 停用',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序，小的在前',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_sys_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RBAC 角色';

-- ------------------------------------------------------------
-- 2. RBAC：权限点
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    perm_code VARCHAR(64) NOT NULL COMMENT '权限码，如 member:plan:manage',
    perm_name VARCHAR(64) NOT NULL COMMENT '权限名称',
    module VARCHAR(32) NOT NULL COMMENT '所属模块，用于界面分组',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '模块内排序',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_sys_permission_code (perm_code),
    INDEX idx_sys_permission_module (module)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RBAC 权限点';

-- ------------------------------------------------------------
-- 3. RBAC：角色-权限
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    role_id BIGINT NOT NULL COMMENT '角色 ID',
    perm_id BIGINT NOT NULL COMMENT '权限 ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_role_perm (role_id, perm_id),
    INDEX idx_role_perm_perm (perm_id),
    CONSTRAINT fk_role_perm_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE,
    CONSTRAINT fk_role_perm_perm FOREIGN KEY (perm_id) REFERENCES sys_permission (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RBAC 角色权限关联';

-- ------------------------------------------------------------
-- 4. RBAC：用户-角色
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '用户 ID',
    role_id BIGINT NOT NULL COMMENT '角色 ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_user_role (user_id, role_id),
    INDEX idx_user_role_role (role_id),
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RBAC 用户角色关联';

-- ------------------------------------------------------------
-- 5. 会员权益（三档，额度可在后台自由设置，-1 表示不限制）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS member_plan (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    level VARCHAR(16) NOT NULL COMMENT '等级编码：FREE / PLUS / PRO',
    level_name VARCHAR(32) NOT NULL COMMENT '等级名称',
    description VARCHAR(200) NULL COMMENT '一句话卖点',
    price_month DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '每月价格（人民币）',
    monitor_group_limit INT NOT NULL DEFAULT -1 COMMENT '监控分组上限，-1 不限',
    monitor_item_limit INT NOT NULL DEFAULT -1 COMMENT '监控饰品总数上限，-1 不限',
    open_api_enabled TINYINT NOT NULL DEFAULT 0 COMMENT '1 开放接口可用，0 不可用',
    open_api_token_limit INT NOT NULL DEFAULT 0 COMMENT '可创建令牌数，-1 不限',
    open_api_rate_limit_per_minute INT NOT NULL DEFAULT 0 COMMENT '每个令牌每分钟调用上限，-1 跟随接口配置',
    ai_monthly_limit INT NOT NULL DEFAULT 0 COMMENT 'AI 每月可用次数，-1 不限（预留）',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '展示排序',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1 上架，0 下架',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_member_plan_level (level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员权益配置';

-- ------------------------------------------------------------
-- 6. 会员订阅记录
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS member_subscription (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '用户 ID',
    level VARCHAR(16) NOT NULL COMMENT '生效等级',
    start_time DATETIME NOT NULL COMMENT '生效开始时间',
    end_time DATETIME NOT NULL COMMENT '生效结束时间',
    source VARCHAR(16) NOT NULL COMMENT '来源：REDEEM 兑换码 / ADMIN 管理员授权 / PAY 支付（预留）',
    code_id BIGINT NULL COMMENT '兑换码 ID',
    operator_id BIGINT NULL COMMENT '操作管理员 ID',
    remark VARCHAR(200) NULL COMMENT '备注',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_member_sub_user (user_id),
    INDEX idx_member_sub_time (end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员订阅记录';

-- ------------------------------------------------------------
-- 7. 会员兑换码（自定义时长、自定义等级）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS member_redeem_code (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    code VARCHAR(32) NOT NULL COMMENT '兑换码，界面展示用',
    level VARCHAR(16) NOT NULL COMMENT '兑换后等级',
    duration_days INT NOT NULL COMMENT '兑换时长（天）',
    status VARCHAR(16) NOT NULL DEFAULT 'UNUSED' COMMENT 'UNUSED 未使用 / USED 已使用 / DISABLED 已停用',
    expire_time DATETIME NULL COMMENT '兑换码本身有效期，NULL 表示永久有效',
    used_by_user_id BIGINT NULL COMMENT '使用人用户 ID',
    used_time DATETIME NULL COMMENT '使用时间',
    batch_no VARCHAR(32) NULL COMMENT '批次号',
    remark VARCHAR(200) NULL COMMENT '备注',
    create_by BIGINT NULL COMMENT '创建管理员 ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_member_redeem_code (code),
    INDEX idx_member_redeem_status (status),
    INDEX idx_member_redeem_batch (batch_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员兑换码';

-- ------------------------------------------------------------
-- 8. AI 使用次数（预留，本期只记录不校验）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS member_ai_usage (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '用户 ID',
    period VARCHAR(7) NOT NULL COMMENT '统计周期 yyyy-MM',
    used_count INT NOT NULL DEFAULT 0 COMMENT '已使用次数',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_member_ai_usage (user_id, period)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 使用次数（预留）';

-- ------------------------------------------------------------
-- 9. 用户表扩展：会员等级与到期时间
-- ------------------------------------------------------------
ALTER TABLE `user`
    ADD COLUMN member_level VARCHAR(16) NOT NULL DEFAULT 'FREE' COMMENT '会员等级：FREE/PLUS/PRO' AFTER role;

ALTER TABLE `user`
    ADD COLUMN member_expire_time DATETIME NULL COMMENT '会员到期时间，NULL 表示非付费会员' AFTER member_level;

UPDATE `user` SET member_level = 'FREE' WHERE member_level IS NULL OR member_level = '';

-- ------------------------------------------------------------
-- 10. 开放平台令牌归属用户（NULL 表示平台令牌，保持仅管理员管理）
-- ------------------------------------------------------------
ALTER TABLE open_api_token
    ADD COLUMN user_id BIGINT NULL COMMENT '归属用户 ID，NULL 为平台令牌' AFTER id;

ALTER TABLE open_api_token
    ADD INDEX idx_open_api_token_user (user_id);

-- ------------------------------------------------------------
-- 11. 种子数据：角色
-- ------------------------------------------------------------
INSERT INTO sys_role (role_code, role_name, description, builtin, status, sort_order) VALUES
('ADMIN', '管理员', '系统管理员，拥有全部后台权限', 1, 1, 1),
('USER', '普通用户', '默认注册角色，仅可管理个人数据', 1, 1, 2)
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name), description = VALUES(description),
    builtin = VALUES(builtin), status = VALUES(status), sort_order = VALUES(sort_order);

-- ------------------------------------------------------------
-- 12. 种子数据：权限点
-- ------------------------------------------------------------
INSERT INTO sys_permission (perm_code, perm_name, module, sort_order) VALUES
('monitor:item:manage', '饰品监控', '饰品监控', 1),
('monitor:platform:manage', '平台饰品关注', '饰品监控', 2),
('catalog:item:manage', '饰品目录维护', '饰品目录', 1),
('catalog:category:manage', '分类维护', '饰品目录', 2),
('catalog:type:manage', '旧分类维护', '饰品目录', 3),
('market:refresh:manage', '大盘数据刷新', '行情', 1),
('trade:log:view', '操作日志', '交易', 1),
('openapi:endpoint:manage', '开放接口管理', '开放平台', 1),
('openapi:token:manage', '平台令牌管理', '开放平台', 2),
('openapi:log:view', '调用日志', '开放平台', 3),
('openapi:self', '我的开放令牌', '开放平台', 4),
('member:self', '会员中心', '会员', 1),
('member:plan:manage', '会员权益管理', '会员', 2),
('member:code:manage', '兑换码管理', '会员', 3),
('member:grant', '会员授权', '会员', 4),
('system:user:manage', '用户管理', '系统', 1),
('system:role:manage', '角色权限', '系统', 2),
('system:cache:manage', '缓存管理', '系统', 3),
('system:job:manage', '定时任务', '系统', 4),
('system:thirdparty:manage', '第三方接口监控', '系统', 5),
('system:task:manage', '任务中心', '系统', 6)
ON DUPLICATE KEY UPDATE perm_name = VALUES(perm_name), module = VALUES(module), sort_order = VALUES(sort_order);

-- 管理员拥有全部权限
INSERT IGNORE INTO sys_role_permission (role_id, perm_id)
SELECT r.id, p.id FROM sys_role r CROSS JOIN sys_permission p WHERE r.role_code = 'ADMIN';

-- 普通用户拥有基础权限（会员等级决定额度，不决定权限）
INSERT IGNORE INTO sys_role_permission (role_id, perm_id)
SELECT r.id, p.id FROM sys_role r JOIN sys_permission p
    ON p.perm_code IN ('member:self', 'openapi:self', 'monitor:item:manage')
WHERE r.role_code = 'USER';

-- ------------------------------------------------------------
-- 13. 迁移存量 user.role 到 user_role
-- ------------------------------------------------------------
INSERT IGNORE INTO user_role (user_id, role_id)
SELECT u.id, r.id FROM `user` u JOIN sys_role r ON r.role_code = u.role;

INSERT IGNORE INTO user_role (user_id, role_id)
SELECT u.id, r.id FROM `user` u JOIN sys_role r ON r.role_code = 'USER'
WHERE u.role IS NULL OR u.role = '' OR u.role NOT IN ('USER', 'ADMIN');

-- ------------------------------------------------------------
-- 14. 三档会员默认额度（INSERT IGNORE：重复执行不会覆盖后台改过的值）
-- ------------------------------------------------------------
INSERT IGNORE INTO member_plan
(level, level_name, description, price_month, monitor_group_limit, monitor_item_limit,
 open_api_enabled, open_api_token_limit, open_api_rate_limit_per_minute, ai_monthly_limit, sort_order, status)
VALUES
('FREE', '免费版', '体验基础监控，随用随走', 0.00, 3, 20, 0, 0, 0, 50, 1, 1),
('PLUS', '进阶版', '更多监控额度与开放接口', 388.00, 10, 200, 1, 3, 120, 1000, 2, 1),
('PRO', '专业版', '监控不限量，接口更高频', 888.00, -1, 1000, 1, 10, 600, 5000, 3, 1);
