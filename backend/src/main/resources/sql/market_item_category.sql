USE csgo_trading;

CREATE TABLE IF NOT EXISTS market_item_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    market_item_id BIGINT NOT NULL COMMENT '市场目录饰品ID，关联 market_item.id',
    category_id BIGINT NOT NULL COMMENT '分类ID，关联 item_category.id',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_market_item_category (market_item_id, category_id),
    INDEX idx_category_id (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='市场目录饰品与分类多对多关联';

INSERT IGNORE INTO market_item_category (market_item_id, category_id)
SELECT id, category_l1_id
FROM market_item
WHERE category_l1_id IS NOT NULL;

INSERT IGNORE INTO market_item_category (market_item_id, category_id)
SELECT id, category_l2_id
FROM market_item
WHERE category_l2_id IS NOT NULL;

UPDATE item_category SET legacy_item_type_id = NULL;

UPDATE item_category c
INNER JOIN (
    SELECT picked.type_id, picked.category_id
    FROM (
        SELECT it.id AS type_id,
               (
                   SELECT c2.id
                   FROM item_category c2
                   WHERE c2.category_name = it.type_name
                   ORDER BY c2.level DESC, c2.id ASC
                   LIMIT 1
               ) AS category_id
        FROM item_type it
    ) picked
    WHERE picked.category_id IS NOT NULL
) bind ON bind.category_id = c.id
SET c.legacy_item_type_id = bind.type_id;
