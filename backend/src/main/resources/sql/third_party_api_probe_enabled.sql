-- 第三方接口探活开关。可重复执行。
USE csgo_trading;
SET NAMES utf8mb4;

SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'csgo_trading' AND TABLE_NAME = 'third_party_api_status' AND COLUMN_NAME = 'enabled');
SET @sql := IF(@exist = 0,
    'ALTER TABLE third_party_api_status ADD COLUMN enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT ''1开启探活 0关闭'' AFTER status',
    'ALTER TABLE third_party_api_status MODIFY COLUMN enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT ''1开启探活 0关闭''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
UPDATE third_party_api_status SET enabled = 1 WHERE enabled IS NULL;
