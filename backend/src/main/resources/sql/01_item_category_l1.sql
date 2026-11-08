-- 一级分类（若 migration_v2 已执行可跳过）
USE csgo_trading;
INSERT IGNORE INTO item_category (id, parent_id, level, category_name, sort_order) VALUES
(1, NULL, 1, '步枪', 1),(2, NULL, 1, '手枪', 2),(3, NULL, 1, '冲锋枪', 3),(4, NULL, 1, '狙击枪', 4),
(5, NULL, 1, '霰弹枪', 5),(6, NULL, 1, '机枪', 6),(7, NULL, 1, '匕首', 7),(8, NULL, 1, '手套', 8),
(9, NULL, 1, '印花', 9),(10, NULL, 1, '武器箱', 10),(11, NULL, 1, '探员', 11),(12, NULL, 1, '其他', 99);
