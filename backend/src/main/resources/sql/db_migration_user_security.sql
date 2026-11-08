-- ============================================================
-- 用户表：账号启停 + 密码统一重置为 BCrypt(12345678)
-- 执行前：USE csgo_trading;
-- 上线后所有用户请使用密码 12345678 登录
-- ============================================================

USE csgo_trading;
SET NAMES utf8mb4;

-- 账号状态：1=启用，0=禁用
ALTER TABLE `user`
    ADD COLUMN status TINYINT NOT NULL DEFAULT 1 COMMENT '账号状态：1-启用 0-禁用' AFTER role;

-- 密码字段加宽以容纳 BCrypt
ALTER TABLE `user`
    MODIFY COLUMN password VARCHAR(100) NOT NULL COMMENT '登录密码（BCrypt）';

-- 全员密码重置为 12345678（BCrypt strength=10，$2a$ 兼容 Spring BCryptPasswordEncoder）
UPDATE `user`
SET password = '$2a$10$LJsPHyMC7AK2t8voE/4nZuKGIoOuHa.hqlcD8APme4ND2/O/m82.W',
    update_time = NOW();
