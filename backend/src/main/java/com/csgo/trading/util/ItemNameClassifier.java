package com.csgo.trading.util;

import com.csgo.trading.constant.ItemCategoryConstants;
import com.csgo.trading.dto.item.ClassifyResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CSGO 饰品名称智能分类工具。
 * 根据 Steam 市场 hash name 中的关键词、分隔符及磨损后缀，自动识别一级/二级分类。
 * 同时提取 StatTrak、纪念品、磨损等级等属性，用于目录导入与交易记录的自动归类。
 */
public final class ItemNameClassifier {

    private static final Pattern WEAR_PATTERN = Pattern.compile("\\((崭新出厂|略有磨损|久经沙场|破损不堪|战痕累累)\\)$");
    private static final String[] KNIFE_KEYWORDS = {"刺刀", "蝴蝶刀", "折叠刀", "穿肠刀", "猎杀者匕首", "弯刀", "鲍伊猎刀", "暗影双匕", "短剑", "熊刀", "锯齿爪刀", "系绳匕首", "求生匕首", "流浪者匕首", "廓尔喀刀", "爪子刀"};

    /**
     * 根据饰品完整名称执行分类，返回包含多级分类与附加属性的结果对象。
     * 按固定优先级依次匹配：印花 → 胶囊 → 武器箱 → 探员 → 手套 → 匕首 → 枪械 → 其他。
     * 同时解析名称末尾的磨损括号、StatTrak 及纪念品标识，写入 {@link ClassifyResult}。
     * 名称为空时归入「其他」分类，避免后续空指针异常。
     * @param name Steam 市场饰品名称（含磨损后缀），可为 null
     * @return 包含一级/二级分类、磨损及特殊属性标记的分类结果
     */
    public static ClassifyResult classify(String name) {
        ClassifyResult result = new ClassifyResult();
        if (name == null || name.isBlank()) {
            result.setLevel1Name(ItemCategoryConstants.OTHER);
            result.setLevel2Name(ItemCategoryConstants.OTHER);
            return result;
        }

        String trimmed = name.trim();
        result.setStatTrak(trimmed.contains("StatTrak"));
        result.setSouvenir(trimmed.contains("纪念品") || trimmed.toLowerCase().contains("souvenir"));

        Matcher wearMatcher = WEAR_PATTERN.matcher(trimmed);
        if (wearMatcher.find()) {
            result.setWearLevel(wearMatcher.group(1));
        }

        if (trimmed.startsWith("印花 |")) {
            result.setLevel1Name(ItemCategoryConstants.STICKER);
            result.setLevel2Name("印花");
            return result;
        }
        if (trimmed.contains("印花胶囊")) {
            result.setLevel1Name(ItemCategoryConstants.STICKER);
            result.setLevel2Name(trimmed);
            return result;
        }
        if (trimmed.endsWith("武器箱")) {
            result.setLevel1Name(ItemCategoryConstants.CASE);
            result.setLevel2Name(trimmed);
            return result;
        }
        if (trimmed.contains("探员") || trimmed.startsWith("指挥官") || trimmed.contains("特警")) {
            result.setLevel1Name(ItemCategoryConstants.AGENT);
            result.setLevel2Name(extractBeforePipe(trimmed));
            return result;
        }
        if (trimmed.contains("手套") && trimmed.contains("（★）")) {
            result.setLevel1Name(ItemCategoryConstants.GLOVE);
            result.setLevel2Name(extractKnifeOrGloveName(trimmed));
            return result;
        }
        if (trimmed.contains("（★）") && containsKnifeKeyword(trimmed)) {
            result.setLevel1Name(ItemCategoryConstants.KNIFE);
            result.setLevel2Name(extractKnifeOrGloveName(trimmed));
            return result;
        }
        if (trimmed.contains(" | ")) {
            String weaponPart = trimmed.split(" \\| ")[0].trim();
            weaponPart = weaponPart.replace("（StatTrak™）", "").replace("StatTrak™", "").trim();
            String level1 = ItemCategoryConstants.resolveWeaponCategory(weaponPart);
            result.setLevel1Name(level1);
            result.setLevel2Name(normalizeWeaponName(weaponPart));
            return result;
        }
        if (trimmed.contains("（★）")) {
            result.setLevel1Name(ItemCategoryConstants.KNIFE);
            result.setLevel2Name(extractKnifeOrGloveName(trimmed));
            return result;
        }

        result.setLevel1Name(ItemCategoryConstants.OTHER);
        result.setLevel2Name(trimmed);
        return result;
    }

    /**
     * 提取饰品名称中竖线分隔符之前的部分作为二级分类名。
     * CSGO 名称格式通常为「武器名 | 皮肤名」，此方法取左侧武器名段。
     * 不含竖线时返回完整名称。
     * @param name 饰品完整名称
     * @return 竖线前的子串，或原名称
     */
    private static String extractBeforePipe(String name) {
        if (name.contains(" | ")) {
            return name.split(" \\| ")[0].trim();
        }
        return name;
    }

    /**
     * 从匕首或手套名称中提取具体刀型/手套型号。
     * 去除「（★）」稀有度标记及竖线后的皮肤名，保留核心型号文字。
     * 例如「蝴蝶刀（★） | 渐变之色」→「蝴蝶刀」。
     * @param name 饰品完整名称
     * @return 标准化后的刀型或手套型号名称
     */
    private static String extractKnifeOrGloveName(String name) {
        String part = name.contains(" | ") ? name.split(" \\| ")[0].trim() : name;
        int idx = part.indexOf("（★）");
        if (idx > 0) {
            return part.substring(0, idx).trim();
        }
        return part.replace("（★）", "").trim();
    }

    /**
     * 去除武器名中的 StatTrak 前缀标记，得到纯净的武器型号。
     * 处理中英文两种 StatTrak 写法：「（StatTrak™）」与「StatTrak™」。
     * 用于二级分类展示及与 {@link ItemCategoryConstants} 武器映射表匹配。
     * @param weaponPart 竖线左侧的武器名段
     * @return 去除 StatTrak 标记后的武器名称
     */
    private static String normalizeWeaponName(String weaponPart) {
        return weaponPart.replace("（StatTrak™）", "").replace("StatTrak™", "").trim();
    }

    /**
     * 判断饰品名称是否包含已知匕首关键词或稀有度星标。
     * 遍历预置的 {@link #KNIFE_KEYWORDS} 数组进行子串匹配。
     * 含「（★）」但未命中具体刀型关键词时仍视为匕首，兜底覆盖未知刀型。
     * @param name 饰品完整名称
     * @return {@code true} 表示匹配匕首特征，{@code false} 表示非匕首
     */
    private static boolean containsKnifeKeyword(String name) {
        for (String kw : KNIFE_KEYWORDS) {
            if (name.contains(kw)) return true;
        }
        return name.contains("（★）");
    }

    /**
     * 私有构造方法，禁止实例化工具类。
     */
    private ItemNameClassifier() {}
}
