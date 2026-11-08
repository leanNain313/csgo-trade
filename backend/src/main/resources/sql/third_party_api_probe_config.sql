-- 探活配置从 application.yml 迁入 third_party_api_status。先改表，再写入。可重复执行插入段。
USE csgo_trading;

ALTER TABLE third_party_api_status
    ADD COLUMN type VARCHAR(32) NULL COMMENT '平台类型 CSQAQ/STEAMDT/CSQAQ_CRAWL' AFTER name,
    ADD COLUMN type_name VARCHAR(64) NULL COMMENT '类型中文名' AFTER type,
    ADD COLUMN mode VARCHAR(32) NULL COMMENT 'DIRECT直连 CRAWL_QUEUE爬取队列' AFTER type_name,
    ADD COLUMN http_method VARCHAR(16) NULL COMMENT 'GET或POST' AFTER mode,
    ADD COLUMN base_url VARCHAR(500) NULL COMMENT '接口根地址' AFTER http_method,
    ADD COLUMN path VARCHAR(500) NULL COMMENT '路径' AFTER base_url,
    ADD COLUMN query_string VARCHAR(1000) NULL COMMENT '查询串，不含问号' AFTER path,
    ADD COLUMN body TEXT NULL COMMENT 'POST JSON 请求体' AFTER query_string,
    ADD COLUMN sort_order INT NOT NULL DEFAULT 0 COMMENT '展示顺序' AFTER body;

INSERT INTO third_party_api_status
    (code, name, target_url, status, type, type_name, mode, http_method, base_url, path, query_string, body, sort_order)
VALUES
    ('STEAMDT_BROAD_INDEX', '大盘最新指数', 'https://open.steamdt.com/open/cs2/broad/v1/index', 'UNKNOWN', 'STEAMDT', 'SteamDT', 'DIRECT', 'GET', 'https://open.steamdt.com', '/open/cs2/broad/v1/index', NULL, NULL, 1),
    ('CSQAQ_BROAD_KLINE', '大盘 K 线', 'https://api.csqaq.com/api/v1/sub/kline?id=1&type=1day', 'UNKNOWN', 'CSQAQ', 'CSQAQ 官方接口', 'DIRECT', 'GET', 'https://api.csqaq.com', '/api/v1/sub/kline', 'id=1&type=1day', NULL, 2),
    ('CSQAQ_PRICE_BY_HASH', '按 marketHashName 查价', 'https://api.csqaq.com/api/v1/goods/getPriceByMarketHashName', 'UNKNOWN', 'CSQAQ', 'CSQAQ 官方接口', 'DIRECT', 'POST', 'https://api.csqaq.com', '/api/v1/goods/getPriceByMarketHashName', NULL, '{"marketHashNameList":["AK-47 | Redline (Field-Tested)"]}', 3),
    ('CSQAQ_GOOD_IMAGE', '饰品详情图片', 'https://api.csqaq.com/api/v1/info/good?id=1', 'UNKNOWN', 'CSQAQ', 'CSQAQ 官方接口', 'DIRECT', 'GET', 'https://api.csqaq.com', '/api/v1/info/good', 'id=1', NULL, 4),
    ('CSQAQ_BIND_IP', '绑定白名单 IP', 'https://api.csqaq.com/api/v1/sys/bind_local_ip', 'UNKNOWN', 'CSQAQ', 'CSQAQ 官方接口', 'DIRECT', 'POST', 'https://api.csqaq.com', '/api/v1/sys/bind_local_ip', NULL, NULL, 5),
    ('CSQAQ_ALL_GOODS_ID', '全量 goodsId', 'https://api.csqaq.com/api/v1/goods/get_all_goods_id', 'UNKNOWN', 'CSQAQ', 'CSQAQ 官方接口', 'DIRECT', 'POST', 'https://api.csqaq.com', '/api/v1/goods/get_all_goods_id', NULL, NULL, 6),
    ('STEAMDT_SUMMARY', '大盘统计摘要', 'https://www.steamdt.com/api/index/statistics/v1/summary', 'UNKNOWN', 'STEAMDT', 'SteamDT', 'DIRECT', 'GET', 'https://www.steamdt.com', '/api/index/statistics/v1/summary', NULL, NULL, 7),
    ('CSQAQ_CRAWL_HEALTH', '健康检查', 'http://122.51.49.208:8091/health', 'UNKNOWN', 'CSQAQ_CRAWL', 'CSQAQ 爬取服务', 'CRAWL_QUEUE', 'GET', 'http://122.51.49.208:8091', '/health', NULL, NULL, 8),
    ('CSQAQ_CRAWL_KLINE', '饰品 K 线全量', 'http://122.51.49.208:8091/api/csqaq/kline?goodId=1&plat=2&periods=1day&full=false&maxPages=1', 'UNKNOWN', 'CSQAQ_CRAWL', 'CSQAQ 爬取服务', 'CRAWL_QUEUE', 'GET', 'http://122.51.49.208:8091', '/api/csqaq/kline', 'goodId=1&plat=2&periods=1day&full=false&maxPages=1', NULL, 9),
    ('CSQAQ_CRAWL_KLINE_DELTA', '饰品 K 线差量', 'http://122.51.49.208:8091/api/csqaq/kline/delta?goodId=1&plat=2&periods=1day', 'UNKNOWN', 'CSQAQ_CRAWL', 'CSQAQ 爬取服务', 'CRAWL_QUEUE', 'GET', 'http://122.51.49.208:8091', '/api/csqaq/kline/delta', 'goodId=1&plat=2&periods=1day', NULL, 10)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    target_url = VALUES(target_url),
    type = VALUES(type),
    type_name = VALUES(type_name),
    mode = VALUES(mode),
    http_method = VALUES(http_method),
    base_url = VALUES(base_url),
    path = VALUES(path),
    query_string = VALUES(query_string),
    body = VALUES(body),
    sort_order = VALUES(sort_order);
