CSQAQ 饰品目录 SQL 导入说明
========================
饰品总数：25348
二级分类数：643

字段说明（market_item 表）：
  id       = 系统内部目录ID（本系统主键，导入时显式指定 1~25348）
  good_id  = CSQAQ 第三方平台饰品ID（来自 JSON 的 id 字段）

执行顺序（在 csgo_trading 库）：
1. 确保已执行 migration_v2.sql（建表 + 一级分类）
2. 02_item_category_l2.sql 或 import_all_data_navicat.sql
3. member_rbac.sql（RBAC 角色权限 + 三档会员表 + 用户会员字段，可重复执行）

会员体系补充说明：
- 三档额度（FREE / PLUS / PRO）落在 member_plan 表，后台「会员权益管理」可改，-1 表示不限制
- 会员开通只走兑换码（会员中心核销）或管理员授权；支付仅界面预留
- RBAC 权限点落库在 sys_permission，控制器用 @RequirePermission 声明，后台「角色权限」分配
