package com.csgo.trading.enums;

/**
 * CSQAQ 第三方接口策略枚举：统一登记任务类型与 Spring 容器 Bean 名。
 * <p>
 * 新增接口时：实现 {@link com.csgo.trading.client.csqaq.AbstractCsqaqApiStrategy}，
 * 并在本枚举追加一项（beanName 须与 {@code @Component} 名称一致）。
 * </p>
 */
public enum CsqaqApiStrategyEnum {
    /** 按 marketHashName 批量查悠悠有品价格（单任务最多 50 个） */
    PRICE_BY_HASH(BeanNames.PRICE_BY_HASH, "按 marketHashName 批量查价"),
    /** 按 goodId 拉取饰品图片 */
    GOOD_IMAGE(BeanNames.GOOD_IMAGE, "按 goodId 拉取饰品图"),
    /** 大盘 K 线 */
    BROAD_KLINE(BeanNames.BROAD_KLINE, "大盘 K 线"),
    /** 大盘指数详情 */
    BROAD_INDEX(BeanNames.BROAD_INDEX, "大盘指数详情"),
    /** 绑定白名单 IP */
    BIND_IP(BeanNames.BIND_IP, "绑定白名单 IP"),
    /** 全量 goodsId（调试/管理） */
    ALL_GOODS_ID(BeanNames.ALL_GOODS_ID, "全量 goodsId");

    private final String beanName;
    private final String description;

    CsqaqApiStrategyEnum(String beanName, String description) {
        this.beanName = beanName;
        this.description = description;
    }

    /**
     * @return Spring 容器中策略 Bean 名称
     */
    public String getBeanName() {
        return beanName;
    }

    /**
     * @return 接口用途说明
     */
    public String getDescription() {
        return description;
    }

    /**
     * 策略 Bean 名常量，供 {@code @Component} 注解引用（须为编译期常量）。
     */
    public static final class BeanNames {
        public static final String PRICE_BY_HASH = "csqaqPriceByHashStrategy";
        public static final String GOOD_IMAGE = "csqaqGoodImageStrategy";
        public static final String BROAD_KLINE = "csqaqBroadKlineStrategy";
        public static final String BROAD_INDEX = "csqaqBroadIndexStrategy";
        public static final String BIND_IP = "csqaqBindIpStrategy";
        public static final String ALL_GOODS_ID = "csqaqAllGoodsIdStrategy";

        private BeanNames() {
        }
    }
}
