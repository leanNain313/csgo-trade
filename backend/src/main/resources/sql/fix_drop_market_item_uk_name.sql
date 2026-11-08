-- 修复 market_item.uk_name 唯一约束导致导入失败
-- CSQAQ 源数据有 43 组重复中文名（共 132 条），应以 good_id 为唯一标识
USE csgo_trading;

SET @exist := (SELECT COUNT(*) FROM information_schema.statistics
    WHERE TABLE_SCHEMA = 'csgo_trading' AND TABLE_NAME = 'market_item' AND INDEX_NAME = 'uk_name');
SET @sql := IF(@exist > 0, 'ALTER TABLE market_item DROP INDEX uk_name', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @exist := (SELECT COUNT(*) FROM information_schema.statistics
    WHERE TABLE_SCHEMA = 'csgo_trading' AND TABLE_NAME = 'market_item' AND INDEX_NAME = 'idx_name');
SET @sql := IF(@exist = 0, 'ALTER TABLE market_item ADD INDEX idx_name (name(191))', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
