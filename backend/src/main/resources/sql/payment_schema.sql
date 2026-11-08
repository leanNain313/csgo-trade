-- ============================================================
-- 支付模块基础表（支付宝电脑网站支付 + 退款 + 对账）
-- 执行前请先 USE csgo_trading;
-- 本脚本可重复执行：建表用 IF NOT EXISTS，种子用 INSERT IGNORE / ON DUPLICATE KEY。
-- 金额统一 DECIMAL(12,2)，单位元；时间统一 DATETIME，业务时区 Asia/Shanghai。
-- 说明：本脚本不保存应用私钥与支付宝公钥，密钥由部署环境变量注入。
-- ============================================================

USE csgo_trading;
SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. 商户支付订单：下单即写入，支付成功后置 PAID
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pay_order (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_no VARCHAR(19) NOT NULL COMMENT '商户订单号，yyyyMMdd + 5 位当日递增序号',
    user_id BIGINT NOT NULL COMMENT '下单用户 ID',
    plan_level VARCHAR(16) NOT NULL COMMENT '购买的会员等级编码：PLUS / PRO',
    duration_months INT NOT NULL DEFAULT 1 COMMENT '购买月数，最少 1 个月',
    subject VARCHAR(128) NOT NULL COMMENT '订单标题，传给支付宝 subject',
    amount DECIMAL(12, 2) NOT NULL COMMENT '订单金额（元），仅由服务端按档位价格计算',
    status VARCHAR(24) NOT NULL DEFAULT 'CREATED' COMMENT '订单状态：CREATED 待支付 / PAYING 支付中 / PAID 已支付 / CLOSED 已关闭 / REFUNDING 退款中 / PART_REFUNDED 部分退款 / REFUNDED 已退款',
    expire_time DATETIME NOT NULL COMMENT '支付超时时间，超过后由对账任务关闭',
    paid_time DATETIME NULL COMMENT '支付成功时间，未支付为空',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_pay_order_no (order_no) COMMENT '订单号唯一，防止重复下单与重复落账',
    KEY idx_pay_order_user_status (user_id, status, create_time) COMMENT '按用户查我的订单',
    KEY idx_pay_order_status_expire (status, expire_time) COMMENT '对账任务扫描超时未支付订单'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商户支付订单';

-- ------------------------------------------------------------
-- 2. 支付流水：一笔订单对应一条商户交易号，记录渠道返回状态
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pay_record (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_no VARCHAR(19) NOT NULL COMMENT '关联的商户订单号',
    channel VARCHAR(24) NOT NULL DEFAULT 'ALIPAY' COMMENT '支付渠道编码，当前仅 ALIPAY',
    out_trade_no VARCHAR(64) NOT NULL COMMENT '提交给渠道的商户交易号，与订单号一致',
    provider_trade_no VARCHAR(64) NULL COMMENT '渠道交易号（支付宝 trade_no），未支付为空',
    amount DECIMAL(12, 2) NOT NULL COMMENT '渠道确认的实收金额（元）',
    status VARCHAR(24) NOT NULL DEFAULT 'WAIT_BUYER_PAY' COMMENT '流水状态：WAIT_BUYER_PAY 等待付款 / SUCCESS 成功 / CLOSED 已关闭 / ABNORMAL 金额或状态异常待人工处理',
    notify_payload MEDIUMTEXT NULL COMMENT '已验签的异步通知或查单原始报文，敏感数据仅后台受控查看',
    paid_at DATETIME NULL COMMENT '渠道确认的收款时间，未支付为空',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_pay_record_out_trade (out_trade_no) COMMENT '商户交易号唯一，保证一单一流水',
    UNIQUE KEY uk_pay_record_provider_trade (provider_trade_no) COMMENT '渠道交易号唯一，防止同一笔渠道交易落到两单',
    KEY idx_pay_record_order_status (order_no, status) COMMENT '按订单查流水与对账'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付流水';

-- ------------------------------------------------------------
-- 3. 退款流水：实际发给渠道的退款请求与结果
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS refund_record (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    refund_no VARCHAR(64) NOT NULL COMMENT '退款单号，映射支付宝 out_request_no，失败重试复用同一单号',
    order_no VARCHAR(19) NOT NULL COMMENT '关联的商户订单号',
    provider_trade_no VARCHAR(64) NULL COMMENT '渠道交易号（支付宝 trade_no）',
    provider_refund_no VARCHAR(64) NULL COMMENT '渠道退款号，渠道返回后回填',
    amount DECIMAL(12, 2) NOT NULL COMMENT '本次退款金额（元）',
    reason VARCHAR(255) NULL COMMENT '退款原因',
    status VARCHAR(24) NOT NULL DEFAULT 'REQUESTED' COMMENT '退款状态：REQUESTED 已请求结果未知 / PROCESSING 处理中 / SUCCESS 成功 / FAILED 失败可重试',
    operator_id BIGINT NULL COMMENT '发起退款的管理员用户 ID',
    requested_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '退款请求时间',
    completed_at DATETIME NULL COMMENT '退款完成时间，未完成或未知为空',
    result_payload MEDIUMTEXT NULL COMMENT '渠道返回结果或失败原因摘要',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_refund_record_no (refund_no) COMMENT '退款单号唯一，保证渠道退款幂等',
    KEY idx_refund_record_order_status (order_no, status) COMMENT '按订单累计退款金额与对账'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退款流水';

-- ------------------------------------------------------------
-- 4. 待退款任务：管理员在订单管理界面发起退款时写入，由后台任务执行
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS refund_task (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    task_no VARCHAR(64) NOT NULL COMMENT '待退款任务号，同时作为退款单号使用',
    order_no VARCHAR(19) NOT NULL COMMENT '关联的商户订单号',
    refund_amount DECIMAL(12, 2) NOT NULL COMMENT '申请退款金额（元），不得超过订单可退余额',
    reason VARCHAR(255) NULL COMMENT '退款原因',
    operator_id BIGINT NOT NULL COMMENT '发起退款的管理员用户 ID',
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING' COMMENT '任务状态：PENDING 待执行 / PROCESSING 执行中 / DONE 已完成 / FAILED 失败待重试',
    attempt_count INT NOT NULL DEFAULT 0 COMMENT '已尝试执行次数，用于计算重试间隔',
    next_retry_at DATETIME NULL COMMENT '下次重试时间，为空表示不自动重试或不限制',
    last_error VARCHAR(1000) NULL COMMENT '最近一次失败原因',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_refund_task_no (task_no) COMMENT '任务号唯一，避免重复退款',
    KEY idx_refund_task_status_retry (status, next_retry_at) COMMENT '执行器扫描到期可执行任务',
    KEY idx_refund_task_order (order_no) COMMENT '按订单查看退款任务'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员待退款任务';

-- ------------------------------------------------------------
-- 5. 支付异常：金额不符、重复支付、对账差异等留痕，由管理员处理
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pay_exception (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    exception_no VARCHAR(64) NOT NULL COMMENT '异常单编号，系统生成',
    order_no VARCHAR(19) NULL COMMENT '关联的商户订单号，未知订单时可为空',
    pay_record_id BIGINT NULL COMMENT '关联的支付流水主键',
    refund_record_id BIGINT NULL COMMENT '关联的退款流水主键',
    exception_type VARCHAR(48) NOT NULL COMMENT '异常类型：SIGN_INVALID 验签失败 / APP_ID_MISMATCH 应用不符 / AMOUNT_MISMATCH 金额不符 / UNKNOWN_ORDER 未知订单 / PAID_AFTER_CLOSED 关闭后收款 / RECONCILE_DIFF 对账差异 / REFUND_OVERFLOW 超额退款 / CHANNEL_ERROR 渠道异常',
    expected_amount DECIMAL(12, 2) NULL COMMENT '本地预期金额（元）',
    actual_amount DECIMAL(12, 2) NULL COMMENT '渠道实际金额（元）',
    details JSON NULL COMMENT '差异详情 JSON，便于排查',
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN' COMMENT '处理状态：OPEN 待处理 / PROCESSING 处理中 / RESOLVED 已解决 / IGNORED 已忽略',
    resolution VARCHAR(1000) NULL COMMENT '处理结论与处置方式',
    resolved_by BIGINT NULL COMMENT '处理管理员用户 ID',
    resolved_at DATETIME NULL COMMENT '处理完成时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_pay_exception_no (exception_no) COMMENT '异常编号唯一',
    KEY idx_pay_exception_status_time (status, create_time) COMMENT '后台按状态分页查看异常',
    KEY idx_pay_exception_order (order_no) COMMENT '按订单追溯异常'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付及对账异常';

-- ------------------------------------------------------------
-- 6. 支付渠道配置：AppID 与回调地址等元数据，密钥不入库
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pay_channel_config (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    channel_code VARCHAR(24) NOT NULL COMMENT '渠道编码，当前仅 ALIPAY',
    environment VARCHAR(16) NOT NULL DEFAULT 'SANDBOX' COMMENT '运行环境：SANDBOX 沙箱 / PRODUCTION 正式',
    app_id VARCHAR(64) NOT NULL COMMENT '支付宝开放平台 AppID',
    gateway_url VARCHAR(255) NOT NULL COMMENT '支付宝网关地址',
    notify_url VARCHAR(500) NOT NULL COMMENT '异步通知地址，需公网可访问，http/https 均可',
    return_url VARCHAR(500) NOT NULL COMMENT '支付完成后浏览器同步回跳地址',
    sign_type VARCHAR(16) NOT NULL DEFAULT 'RSA2' COMMENT '签名算法，固定 RSA2',
    charset VARCHAR(16) NOT NULL DEFAULT 'UTF-8' COMMENT '报文编码',
    app_private_key_cipher TEXT NULL COMMENT '应用私钥密文，AES-256-CBC 加密后的 Base64(IV+密文)，为空时回退环境变量 ALIPAY_APP_PRIVATE_KEY',
    alipay_public_key_cipher TEXT NULL COMMENT '支付宝公钥密文，AES-256-CBC 加密后的 Base64(IV+密文)，为空时回退环境变量 ALIPAY_PUBLIC_KEY',
    enabled TINYINT NOT NULL DEFAULT 0 COMMENT '1 启用，0 停用；停用后不允许下单与拉起支付',
    updated_by BIGINT NULL COMMENT '最后修改的管理员用户 ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_pay_channel_code (channel_code) COMMENT '同一渠道只保留一条配置'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付渠道配置（密钥以密文保存）';

-- 已建过表的环境升级请执行同目录下的 payment_channel_keys.sql 补密钥密文列。

-- 种子：沙箱渠道占位行。app_id 与回调地址请在后台「支付管理 - 渠道配置」填写后再启用。
INSERT IGNORE INTO pay_channel_config
(channel_code, environment, app_id, gateway_url, notify_url, return_url, sign_type, charset, enabled)
VALUES
('ALIPAY', 'SANDBOX', '', 'https://openapi-sandbox.dl.alipaydev.com/gateway.do',
 'https://example.com/api/pay/notify/alipay', 'https://example.com/member', 'RSA2', 'UTF-8', 0);

-- 种子：支付相关权限点。管理员默认拥有全部权限，普通用户不需要。
INSERT INTO sys_permission (perm_code, perm_name, module, sort_order) VALUES
('pay:order:manage', '支付订单与退款', '支付', 1),
('pay:config:manage', '支付渠道配置', '支付', 2)
ON DUPLICATE KEY UPDATE perm_name = VALUES(perm_name), module = VALUES(module), sort_order = VALUES(sort_order);

INSERT IGNORE INTO sys_role_permission (role_id, perm_id)
SELECT r.id, p.id FROM sys_role r JOIN sys_permission p
    ON p.perm_code IN ('pay:order:manage', 'pay:config:manage')
WHERE r.role_code = 'ADMIN';
