USE csgo_trading;
SET NAMES utf8mb4;

SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'csgo_trading' AND TABLE_NAME = 'market_item' AND COLUMN_NAME = 'image_url');
SET @sql := IF(@exist = 0,
    'ALTER TABLE market_item ADD COLUMN image_url VARCHAR(500) NULL COMMENT ''饰品图片URL（CSQAQ详情接口 goods_info.img）'' AFTER market_hash_name',
    'ALTER TABLE market_item MODIFY COLUMN image_url VARCHAR(500) NULL COMMENT ''饰品图片URL（CSQAQ详情接口 goods_info.img）''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
