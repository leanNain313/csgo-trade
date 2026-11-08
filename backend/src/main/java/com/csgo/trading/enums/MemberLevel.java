package com.csgo.trading.enums;

/**
 * 会员等级枚举，固定三档。
 * <p>
 * 等级只决定额度（监控分组、监控饰品、开放接口、AI 次数），不参与 RBAC 权限分配。
 * 具体额度以 {@code member_plan} 表为准，管理员可在后台自由调整。
 * </p>
 */
public enum MemberLevel {
    /** 免费版 */
    FREE("免费版"),
    /** 进阶版 */
    PLUS("进阶版"),
    /** 专业版 */
    PRO("专业版");

    private final String label;

    MemberLevel(String label) {
        this.label = label;
    }

    /**
     * 中文展示名，主要用于计划表未命中时的兜底文案。
     * @return 等级中文名
     */
    public String getLabel() {
        return label;
    }

    /**
     * 解析等级编码，空值或非法值回落到 FREE。
     * @param name 等级编码
     * @return 对应的等级枚举
     */
    public static MemberLevel fromName(String name) {
        if (name != null) {
            for (MemberLevel level : values()) {
                if (level.name().equalsIgnoreCase(name.trim())) {
                    return level;
                }
            }
        }
        return FREE;
    }

    /**
     * 判断 order 是否高于或等于当前等级，用于「是否已拥有更高权益」类判断。
     * @param other 待比较等级
     * @return 当前等级不低于 other 时返回 true
     */
    public boolean atLeast(MemberLevel other) {
        return other != null && this.ordinal() >= other.ordinal();
    }
}
