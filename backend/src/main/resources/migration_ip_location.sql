-- IP 归属地字段扩展
USE csgo_trading;

ALTER TABLE operation_log
  ADD COLUMN ip_country VARCHAR(50) COMMENT '国家',
  ADD COLUMN ip_region VARCHAR(50) COMMENT '省份/地区',
  ADD COLUMN ip_city VARCHAR(50) COMMENT '城市',
  ADD COLUMN ip_isp VARCHAR(100) COMMENT '运营商',
  ADD COLUMN ip_location VARCHAR(200) COMMENT '归属地摘要';
