-- 用户角色：USER 普通用户 / ADMIN 管理员
USE csgo_trading;

ALTER TABLE user
    ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '角色 USER-普通用户 ADMIN-管理员' AFTER email;

-- 将首个用户或用户名为 admin 的账号设为管理员（按需调整）
UPDATE user SET role = 'ADMIN' WHERE username = 'admin' OR id = 1;
