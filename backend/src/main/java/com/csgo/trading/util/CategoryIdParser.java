package com.csgo.trading.util;

import cn.hutool.core.util.StrUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * 把前端逗号分隔的分类 ID 解析成列表。
 * 多个分类之间是「或」关系，空串表示不按分类过滤。
 */
public final class CategoryIdParser {
    private CategoryIdParser() {
    }

    /**
     * 解析分类 ID 字符串。
     * @param raw 逗号分隔的分类 ID，可空
     * @return 分类 ID 列表；空白输入返回空列表
     * @throws RuntimeException 含非数字片段时提示参数不正确
     */
    public static List<Long> parse(String raw) {
        if (StrUtil.isBlank(raw)) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>();
        for (String part : StrUtil.splitTrim(raw, ',')) {
            if (StrUtil.isBlank(part)) {
                continue;
            }
            try {
                ids.add(Long.parseLong(part));
            } catch (NumberFormatException ex) {
                throw new RuntimeException("分类参数不正确");
            }
        }
        return ids;
    }
}
