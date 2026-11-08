package com.csgo.trading.constant;

/**
 * RBAC 权限码常量。
 * <p>
 * 权限码与 {@code sys_permission.perm_code} 一一对应，控制器方法用
 * {@link com.csgo.trading.annotation.RequirePermission} 声明。新增权限时需同时更新
 * 建表脚本 {@code sql/member_rbac.sql} 与后台「角色权限」界面的分配。
 * </p>
 */
public final class PermissionCodes {

    // ---------- 饰品监控 ----------
    /** 饰品监控（个人） */
    public static final String MONITOR_ITEM = "monitor:item:manage";
    /** 平台饰品关注 */
    public static final String MONITOR_PLATFORM = "monitor:platform:manage";

    // ---------- 饰品目录 ----------
    /** 饰品目录维护 */
    public static final String CATALOG_ITEM = "catalog:item:manage";
    /** 分类维护 */
    public static final String CATALOG_CATEGORY = "catalog:category:manage";
    /** 旧分类维护 */
    public static final String CATALOG_TYPE = "catalog:type:manage";

    // ---------- 行情 ----------
    /** 大盘数据刷新 */
    public static final String MARKET_REFRESH = "market:refresh:manage";

    // ---------- 交易 ----------
    /** 操作日志 */
    public static final String TRADE_LOG = "trade:log:view";

    // ---------- 开放平台 ----------
    /** 开放接口管理 */
    public static final String OPENAPI_ENDPOINT = "openapi:endpoint:manage";
    /** 平台令牌管理 */
    public static final String OPENAPI_TOKEN = "openapi:token:manage";
    /** 调用日志 */
    public static final String OPENAPI_LOG = "openapi:log:view";
    /** 我的开放令牌（会员自助） */
    public static final String OPENAPI_SELF = "openapi:self";

    // ---------- 会员 ----------
    /** 会员中心（个人） */
    public static final String MEMBER_SELF = "member:self";
    /** 会员权益管理 */
    public static final String MEMBER_PLAN = "member:plan:manage";
    /** 兑换码管理 */
    public static final String MEMBER_CODE = "member:code:manage";
    /** 会员授权 */
    public static final String MEMBER_GRANT = "member:grant";

    // ---------- 支付 ----------
    /** 支付订单管理与退款 */
    public static final String PAY_ORDER = "pay:order:manage";
    /** 支付渠道配置 */
    public static final String PAY_CONFIG = "pay:config:manage";

    // ---------- 系统 ----------
    /** 用户管理 */
    public static final String SYSTEM_USER = "system:user:manage";
    /** 角色权限 */
    public static final String SYSTEM_ROLE = "system:role:manage";
    /** 缓存管理 */
    public static final String SYSTEM_CACHE = "system:cache:manage";
    /** 定时任务 */
    public static final String SYSTEM_JOB = "system:job:manage";
    /** 第三方接口监控 */
    public static final String SYSTEM_THIRD_PARTY = "system:thirdparty:manage";
    /** 任务中心 */
    public static final String SYSTEM_TASK = "system:task:manage";

    private PermissionCodes() {
    }
}
