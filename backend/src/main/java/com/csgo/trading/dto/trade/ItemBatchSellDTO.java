package com.csgo.trading.dto.trade;

import lombok.Data;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.Valid;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 批量卖出请求 DTO。
 * <p>
 * 封装一次提交多件 CSGO 饰品的卖出清单，用于批量卖出页面。
 * 列表中每个元素遵循 {@link ItemSellDTO} 的校验规则，
 * 服务端逐条创建 SELL 交易流水并标记饰品为已售。
 * </p>
 */
@Data
@Schema(description = "批量卖出请求 DTO")
public class ItemBatchSellDTO {
    /** 卖出饰品列表，至少包含一条有效卖出记录 */
    @Schema(description = "卖出饰品列表，至少包含一条有效卖出记录", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "卖出列表不能为空")
    @Valid
    private List<ItemSellDTO> items;
}
