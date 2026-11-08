package com.csgo.trading.dto.item;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 饰品名称自动分类结果 DTO。
 * <p>
 * 由 {@link com.csgo.trading.util.ItemNameClassifier} 解析 CSGO 饰品名称后
 * 输出的结构化分类信息，用于市场目录导入时自动填充一级/二级分类、
 * 磨损等级及 StatTrak/纪念品属性。
 * </p>
 */

@Data

@Schema(description = "饰品名称自动分类结果 DTO")
public class ClassifyResult {

    /** 解析得出的一级分类名称，如「步枪」 */
    @Schema(description = "解析得出的一级分类名称，如「步枪」")
    private String level1Name;
    /** 解析得出的二级分类名称，如「AK-47」 */
    @Schema(description = "解析得出的二级分类名称，如「AK-47」")
    private String level2Name;
    /** 解析得出的磨损等级，如「久经沙场」 */
    @Schema(description = "解析得出的磨损等级，如「久经沙场」")
    private String wearLevel;
    /** 是否为 StatTrak 计数版 */
    @Schema(description = "是否为 StatTrak 计数版")
    private boolean statTrak;
    /** 是否为纪念品（Souvenir） */
    @Schema(description = "是否为纪念品（Souvenir）")
    private boolean souvenir;
}
