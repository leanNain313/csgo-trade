package com.csgo.trading.dto.trade;

import lombok.Data;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.Valid;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 批量购入请求 DTO。
 * <p>
 * 封装一次提交多件 CSGO 饰品的购入清单，用于批量购入页面。
 * 列表中每个元素遵循 {@link ItemPurchaseDTO} 的校验规则，
 * 服务端逐条创建库存与 BUY 交易流水。
 * </p>
 */
@Data
@Schema(description = "批量购入请求 DTO")
public class ItemBatchPurchaseDTO {
    /** 购入饰品列表，至少包含一条有效购入记录 */
    @Schema(description = "购入饰品列表，至少包含一条有效购入记录", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "购入列表不能为空")
    @Valid
    private List<ItemPurchaseDTO> items;
}
