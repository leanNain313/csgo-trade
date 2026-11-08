-- 监控饰品展示顺序。页面不展示该列，只在拖动后回写。
-- 新库的 item_monitor.sql 已包含本列。旧库缺列时执行一次。

USE csgo_trading;

ALTER TABLE item_monitor
    ADD COLUMN sort_order INT NOT NULL DEFAULT 0 COMMENT '排序，越小越靠前' AFTER remark;
