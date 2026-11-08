-- 已有开放平台库增加「全 IP 开放」开关。新建库直接执行 open_api.sql 即可，不必再跑本脚本。
-- 执行前请先 USE csgo_trading;

ALTER TABLE open_api_token
    ADD COLUMN allow_all_ip TINYINT NOT NULL DEFAULT 0 COMMENT '1 不校验 IP，0 只允许白名单' AFTER status;
