-- SteamDT 大盘 K 线成交额。执行前请先 USE csgo_trading;
-- 已有库执行一次。source=STEAMDT、index_id=0 的时/日/周 K 与 CSQAQ 共用本表。

ALTER TABLE broad_market_kline
    ADD COLUMN turnover DECIMAL(18, 2) NULL COMMENT '成交额' AFTER volume;
