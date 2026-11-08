-- ============================================================
-- 支付宝密钥改为可在后台维护：为 pay_channel_config 补两个密文列
-- 执行前请先 USE csgo_trading;
-- 幂等性：MySQL 8.0 不支持 ADD COLUMN IF NOT EXISTS，用 information_schema 判断后再执行。
-- 密钥以 AES-256-CBC 加密保存，主密钥来自环境变量 PAY_SECRET_KEY，不入库。
-- 密文列留空时仍回退到环境变量 ALIPAY_APP_PRIVATE_KEY / ALIPAY_PUBLIC_KEY。
-- ============================================================

USE csgo_trading;
SET NAMES utf8mb4;

SET @ddl_key := (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE pay_channel_config ADD COLUMN app_private_key_cipher TEXT NULL COMMENT ''应用私钥密文，AES-256-CBC 加密后的 Base64(IV+密文)，为空时回退环境变量 ALIPAY_APP_PRIVATE_KEY'' AFTER charset',
        'SELECT ''app_private_key_cipher 已存在，跳过'' AS result'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'csgo_trading'
      AND TABLE_NAME = 'pay_channel_config'
      AND COLUMN_NAME = 'app_private_key_cipher'
);
PREPARE stmt_key FROM @ddl_key;
EXECUTE stmt_key;
DEALLOCATE PREPARE stmt_key;

SET @ddl_public := (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE pay_channel_config ADD COLUMN alipay_public_key_cipher TEXT NULL COMMENT ''支付宝公钥密文，AES-256-CBC 加密后的 Base64(IV+密文)，为空时回退环境变量 ALIPAY_PUBLIC_KEY'' AFTER app_private_key_cipher',
        'SELECT ''alipay_public_key_cipher 已存在，跳过'' AS result'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'csgo_trading'
      AND TABLE_NAME = 'pay_channel_config'
      AND COLUMN_NAME = 'alipay_public_key_cipher'
);
PREPARE stmt_public FROM @ddl_public;
EXECUTE stmt_public;
DEALLOCATE PREPARE stmt_public;
