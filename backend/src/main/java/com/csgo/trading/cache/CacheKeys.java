package com.csgo.trading.cache;

/**
 * Redis 缓存键名常量与构建工具类。
 * 统一管理所有缓存 key 的前缀、命名规则及模式匹配表达式。
 * 避免业务代码硬编码 key 字符串导致命名不一致或批量失效遗漏。
 */
public final class CacheKeys {

    /** 所有业务缓存 key 的统一前缀 */
    public static final String PREFIX = "cache:";
    /** 分类树完整结构的固定缓存键 */
    public static final String CATEGORY_TREE = PREFIX + "category:tree";
    /**
     * 构建指定父分类下的二级分类列表缓存键。
     * parentId 为 null 时使用 "all" 占位，表示查询全部二级分类。
     * 返回形如 {@code cache:category:level2:123} 的 key。
     * @param parentId 一级分类 ID，null 表示不限父级
     * @return Redis 缓存键字符串
     */
    public static String categoryLevel2(Long parentId) {
        return PREFIX + "category:level2:" + (parentId == null ? "all" : parentId);
    }

    /**
     * 构建单个饰品详情的缓存键。
     * 以 CSQAQ goodId 为唯一标识，供饰品详情页快速读取。
     * @param goodId CSQAQ 饰品 ID
     * @return Redis 缓存键字符串
     */
    public static String marketGood(Integer goodId) {
        return PREFIX + "market:good:" + goodId;
    }

    /**
     * 构建饰品图片缺失标记的缓存键。
     * 当 CSQAQ 图片接口确认某 goodId 无图片时写入，避免重复无效请求。
     * @param goodId CSQAQ 饰品 ID
     * @return Redis 缓存键字符串
     */
    public static String marketImageMiss(Integer goodId) {
        return PREFIX + "market:image:miss:" + goodId;
    }

    /**
     * 构建饰品搜索建议结果的缓存键。
     * key 由二级分类 ID、返回条数 limit 及关键词组成，确保不同查询条件独立缓存。
     * 关键词为 null 或 blank 时按空字符串处理。
     * @param categoryL2Id 二级分类 ID 过滤条件，null 表示不限分类
     * @param keyword      搜索关键词
     * @param limit        返回结果条数上限
     * @return Redis 缓存键字符串
     */
    public static String marketSuggest(Long categoryL2Id, String keyword, int limit) {
        String kw = keyword == null ? "" : keyword.trim();
        return PREFIX + "market:suggest:" + (categoryL2Id == null ? "all" : categoryL2Id)
                + ":" + limit + ":" + kw;
    }

    /** 分类相关缓存的模式匹配表达式，用于批量失效 */
    public static final String CATEGORY_PATTERN = PREFIX + "category:*";
    /** 饰品详情缓存的模式匹配表达式 */
    public static final String MARKET_GOOD_PATTERN = PREFIX + "market:good:*";
    /** 搜索建议缓存的模式匹配表达式 */
    public static final String MARKET_SUGGEST_PATTERN = PREFIX + "market:suggest:*";
    /** @deprecated 迁移期仅用于删除，新数据按 {@link #catalogCategoryL2(Long)} 分片存储 */
    @Deprecated
    public static final String CATALOG_CATEGORY_TREE = PREFIX + "catalog:category:tree";
    /** @deprecated 迁移期仅用于删除，新数据按 {@link #catalogMarketByL2(Long)} 分片存储 */
    @Deprecated
    public static final String CATALOG_MARKET_ALL = PREFIX + "catalog:market:all";
    /** 启动预热用的一级分类列表缓存键（不含 children） */
    public static final String CATALOG_CATEGORY_L1_ALL = PREFIX + "catalog:category:tree:l1:all";
    /** 饰品目录分片缓存的模式匹配表达式 */
    public static final String CATALOG_MARKET_PATTERN = PREFIX + "catalog:market:*";
    /** 分类树分片缓存的模式匹配表达式（含 l1:all 与各 L2 分片） */
    public static final String CATALOG_CATEGORY_TREE_PATTERN = PREFIX + "catalog:category:tree:*";
    /** 目录缓存元信息键，记录预热时间与数据版本等 */
    public static final String CATALOG_META = PREFIX + "catalog:meta";

    /**
     * 构建指定二级分类下的饰品目录分片缓存键。
     * categoryL2Id 为 null 时使用 0:0 占位，存放无二级分类的饰品。
     * 返回形如 {@code cache:catalog:market:205:5} 的 key。
     *
     * @param categoryL2Id 二级分类 ID，null 表示无分类
     * @return Redis 缓存键字符串
     */
    public static String catalogMarketByL2(Long categoryL2Id) {
        long id = categoryL2Id == null ? 0L : categoryL2Id;
        return PREFIX + "catalog:market:" + id + ":" + (id % 10);
    }

    /**
     * 构建单个二级分类节点的分片缓存键。
     * 返回形如 {@code cache:catalog:category:tree:205:5} 的 key。
     *
     * @param categoryL2Id 二级分类 ID
     * @return Redis 缓存键字符串
     */
    public static String catalogCategoryL2(Long categoryL2Id) {
        long id = categoryL2Id;
        return PREFIX + "catalog:category:tree:" + id + ":" + (id % 10);
    }
    /**
     * 构建指定用户的每日已实现盈亏快照缓存键。
     * 供盈亏日历页面读取某用户的历史每日汇总数据。
     * @param userId 用户 ID
     * @return Redis 缓存键字符串
     */
    public static String profitDaily(Long userId) {
        return PREFIX + "profit:daily:" + userId;
    }

    /** 所有用户盈亏日快照的模式匹配表达式 */
    public static final String PROFIT_DAILY_PATTERN = PREFIX + "profit:daily:*";
    /**
     * 构建指定用户的每日库存浮盈快照缓存键。
     * 记录当日库存浮盈的高低点采样数据，供浮盈曲线展示。
     * @param userId 用户 ID
     * @return Redis 缓存键字符串
     */
    public static String unrealizedDaily(Long userId) {
        return PREFIX + "unrealized:daily:" + userId;
    }

    /** 所有用户浮盈日快照的模式匹配表达式 */
    public static final String UNREALIZED_DAILY_PATTERN = PREFIX + "unrealized:daily:*";
    /** 管理员定时任务配置的 Redis 存储键 */
    public static final String ADMIN_JOBS_CONFIG = "admin:jobs:config";

    /** RBAC 用户权限缓存前缀，按 userId 分别缓存 */
    public static final String RBAC_USER_AUTH_PREFIX = "rbac:user:auth:";
    /** RBAC 用户权限缓存批量失效模式 */
    public static final String RBAC_USER_AUTH_PATTERN = RBAC_USER_AUTH_PREFIX + "*";
    /** 会员权益档位缓存键 */
    public static final String MEMBER_PLANS = "member:plans:all";

    /**
     * 构建指定用户的 RBAC 权限缓存键。
     * @param userId 用户 ID
     * @return Redis 缓存键
     */
    public static String rbacUserAuth(Long userId) {
        return RBAC_USER_AUTH_PREFIX + userId;
    }

    /** 监控饰品市价刷新锁，避免两分钟任务重叠执行 */
    public static final String MONITOR_PRICE_REFRESH_LOCK = PREFIX + "monitor:price:refresh:lock";

    /**
     * 饰品监控与库存共用市价的有效期，单位分钟。
     * 超过该时间的条目按未命中处理，由读取方回源后重新写入。
     */
    public static final long MONITOR_PRICE_TTL_MINUTES = 10L;

    /**
     * 饰品监控与库存共用的市价 Hash 大 key。
     * 按 {@code goodId % 10} 分成 10 个 Hash，小 key 为 goodId。
     * value 为 {@code 价格|写入时间毫秒}，写入后 {@link #MONITOR_PRICE_TTL_MINUTES} 分钟内有效。
     * @param goodId CSQAQ 饰品 ID
     * @return 形如 {@code cache:monitor:price:3} 的 Redis Hash 键
     */
    public static String monitorPriceBucket(int goodId) {
        return PREFIX + "monitor:price:" + Math.floorMod(goodId, 10);
    }

    /** SteamDT 开放平台大盘指数缓存键。换源后使用新键，避免读到旧的 CSQAQ 指数。 */
    public static final String BROAD_MARKET_INDEX = PREFIX + "broad:market:index:steamdt";

    /** 大盘数据刷新元信息缓存键 */
    public static final String BROAD_MARKET_META = PREFIX + "broad:market:meta";

    /** CSQAQ 异步队列多实例消费锁 */
    public static final String CSQAQ_CONSUMER_LOCK = "csqaq:consumer:lock";

    /** CSQAQ IP 绑定最近一次结果 */
    public static final String CSQAQ_BIND_IP_LAST = "csqaq:bind_ip:last";

    /** CSQAQ 全量 goodsId 最近一次调用结果 */
    public static final String CSQAQ_ALL_GOODS_ID_LAST = "csqaq:all_goods_id:last";

    /** CSQAQ 入队短窗口去重键前缀 */
    public static final String CSQAQ_ENQUEUE_DEDUP_PREFIX = "csqaq:enqueue:dedup:";

    /** CSQAQ 插队任务执行结果键前缀，值为 SUCCESS 或 FAIL */
    public static final String CSQAQ_AWAIT_PREFIX = "csqaq:await:";

    /** 爬取服务队列多实例消费锁 */
    public static final String CSQAQ_CRAWL_CONSUMER_LOCK = "csqaq:crawl:consumer:lock";

    /** 爬取服务入队短窗口去重键前缀 */
    public static final String CSQAQ_CRAWL_ENQUEUE_DEDUP_PREFIX = "csqaq:crawl:enqueue:dedup:";

    /**
     * 构建指定类型的大盘 K 线缓存键。
     *
     * @param type K 线类型：1=日线，2=4小时，3=1小时
     */
    public static String broadMarketKline(int type) {
        return PREFIX + "broad:market:kline:" + type;
    }

    /**
     * 已收盘、差量同步不再改写的 K 线缓存键。
     * @param source 数据来源，如 CSQAQ、STEAMDT
     * @param period 周期，如 1hour、1day、1week
     * @return 冷数据键
     */
    public static String broadMarketKlineCold(String source, String period) {
        return PREFIX + "broad:market:kline:" + source + ":" + period + ":cold";
    }

    /**
     * 差量窗口内仍可能变化的 K 线缓存键。
     * @param source 数据来源
     * @param period 周期
     * @return 热数据键
     */
    public static String broadMarketKlineHot(String source, String period) {
        return PREFIX + "broad:market:kline:" + source + ":" + period + ":hot";
    }

    /**
     * 构建 CSQAQ 入队去重键。
     * @param digest 策略类型与参数摘要
     * @return Redis 键
     */
    public static String csqaqEnqueueDedup(String digest) {
        return CSQAQ_ENQUEUE_DEDUP_PREFIX + digest;
    }

    /**
     * 构建插队任务执行结果键。
     * @param requestId 请求追踪 ID
     * @return Redis 键
     */
    public static String csqaqAwait(String requestId) {
        return CSQAQ_AWAIT_PREFIX + requestId;
    }

    /**
     * 构建爬取服务入队去重键。
     * @param digest 策略类型与参数摘要
     * @return Redis 键
     */
    public static String csqaqCrawlEnqueueDedup(String digest) {
        return CSQAQ_CRAWL_ENQUEUE_DEDUP_PREFIX + digest;
    }

    /**
     * 私有构造方法，禁止实例化工具类。
     */
    private CacheKeys() {
    }
}
