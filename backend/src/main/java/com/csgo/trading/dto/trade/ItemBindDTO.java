package com.csgo.trading.dto.trade;

import lombok.Data;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 饰品目录绑定请求 DTO。
 * <p>
 * 用于将用户库存中未关联市场目录的饰品实例，手动绑定到 CSQAQ 平台
 * 的 good_id，以便获取实时市价与未实现盈亏计算。
 * </p>
 */

@Data

@Schema(description = "饰品目录绑定请求 DTO")
public class ItemBindDTO {

    /** 待绑定的库存饰品 ID，关联 {@link com.csgo.trading.entity.trade.Item#id} */
    @Schema(description = "待绑定的库存饰品 ID，关联 id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "饰品ID不能为空")
    private Long itemId;
    /** 要绑定的 CSQAQ 平台饰品 good_id，关联 {@link com.csgo.trading.entity.item.MarketItem#goodId} */
    @Schema(description = "要绑定的 CSQAQ 平台饰品 good_id，关联 goodId", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "CSQAQ饰品ID不能为空")
    private Integer goodId;
}
