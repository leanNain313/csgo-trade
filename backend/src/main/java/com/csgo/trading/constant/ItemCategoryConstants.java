package com.csgo.trading.constant;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * CSGO 饰品一级分类常量及武器名到分类的映射工具。
 * 定义步枪、手枪、匕首、手套等标准一级分类名称。
 * 提供 {@link #resolveWeaponCategory} 方法，将具体武器型号映射到对应一级分类。
 */
public final class ItemCategoryConstants {

    /** 步枪类饰品一级分类 */
    public static final String RIFLE = "步枪";
    /** 手枪类饰品一级分类 */
    public static final String PISTOL = "手枪";
    /** 冲锋枪类饰品一级分类 */
    public static final String SMG = "冲锋枪";
    /** 狙击枪类饰品一级分类 */
    public static final String SNIPER = "狙击枪";
    /** 霰弹枪类饰品一级分类 */
    public static final String SHOTGUN = "霰弹枪";
    /** 机枪类饰品一级分类 */
    public static final String MACHINE_GUN = "机枪";
    /** 匕首类饰品一级分类 */
    public static final String KNIFE = "匕首";
    /** 手套类饰品一级分类 */
    public static final String GLOVE = "手套";
    /** 印花类饰品一级分类 */
    public static final String STICKER = "印花";
    /** 武器箱类饰品一级分类 */
    public static final String CASE = "武器箱";
    /** 探员类饰品一级分类 */
    public static final String AGENT = "探员";
    /** 无法归类的饰品一级分类 */
    public static final String OTHER = "其他";
    private static final Map<String, String> WEAPON_CATEGORY_MAP = new HashMap<>();
    static {
        String[] rifles = {"AK-47", "M4A4", "M4A1-S", "M4A1", "AUG", "SG 553", "加利尔 AR", "法玛斯", "AWP"};
        String[] pistols = {"沙漠之鹰", "格洛克 18 型", "USP 消音版", "P250", "Tec-9", "FN57", "CZ75", "R8 左轮手枪", "双持贝瑞塔", "电击枪"};
        String[] smgs = {"MP7", "MP9", "MAC-10", "UMP-45", "P90", "PP-野牛"};
        String[] snipers = {"SSG 08", "SCAR-20", "G3SG1"};
        String[] shotguns = {"Nova", "XM1014", "MAG-7", "截短霰弹枪"};
        String[] machineGuns = {"M249", "内格夫"};
        for (String w : rifles) WEAPON_CATEGORY_MAP.put(w, RIFLE);
        for (String w : pistols) WEAPON_CATEGORY_MAP.put(w, PISTOL);
        for (String w : smgs) WEAPON_CATEGORY_MAP.put(w, SMG);
        for (String w : snipers) WEAPON_CATEGORY_MAP.put(w, SNIPER);
        for (String w : shotguns) WEAPON_CATEGORY_MAP.put(w, SHOTGUN);
        for (String w : machineGuns) WEAPON_CATEGORY_MAP.put(w, MACHINE_GUN);
        // AWP单独归狙击枪
        WEAPON_CATEGORY_MAP.put("AWP", SNIPER);
    }
    /**
     * 根据武器型号名称解析其所属的一级分类。
     * 优先精确匹配预置映射表，其次尝试前缀匹配（如「AK-47 | 红线」匹配 AK-47）。
     * 仍未命中时通过关键词兜底：含「刺刀/刀/匕首」归匕首，含「手套」归手套，否则归其他。
     * weaponName 为 null 时直接返回 {@link #OTHER}。
     * @param weaponName 武器型号名称，通常为 hash name 竖线左侧部分
     * @return 对应的一级分类常量字符串
     */
    public static String resolveWeaponCategory(String weaponName) {
        if (weaponName == null) return OTHER;
        String normalized = weaponName.trim();
        if (WEAPON_CATEGORY_MAP.containsKey(normalized)) {
            return WEAPON_CATEGORY_MAP.get(normalized);
        }
        for (Map.Entry<String, String> e : WEAPON_CATEGORY_MAP.entrySet()) {
            if (normalized.startsWith(e.getKey())) {
                return e.getValue();
            }
        }
        if (normalized.contains("刺刀") || normalized.contains("刀") || normalized.contains("匕首")) {
            return KNIFE;
        }
        if (normalized.contains("手套")) {
            return GLOVE;
        }
        return OTHER;
    }

    /**
     * 获取系统支持的全部一级分类名称集合。
     * 返回不可变 Set，包含步枪、手枪、冲锋枪等 12 个标准分类。
     * 供前端分类筛选下拉框及目录导入校验使用。
     * @return 所有一级分类名称的不可变集合
     */
    public static Set<String> level1Names() {
        return Set.of(RIFLE, PISTOL, SMG, SNIPER, SHOTGUN, MACHINE_GUN, KNIFE, GLOVE, STICKER, CASE, AGENT, OTHER);
    }

    /**
     * 私有构造方法，禁止实例化常量类。
     */
    private ItemCategoryConstants() {}
}
