package com.csgo.trading.dto.item;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 分类合并请求。
 * <p>
 * 路径上的分类是发起方，会被保留。{@code absorbedId} 是被并入的分类，
 * 它名下尚未挂到发起方的饰品会补上关联，然后该分类被删除。
 * </p>
 */
@Data
@Schema(description = "分类合并请求，被并入的分类会被删除")
public class CategoryMergeDTO {
    /** 被并入的分类 ID。不能是发起合并的分类自己 */
    @Schema(description = "被并入并删除的分类 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择要合并的分类")
    private Long absorbedId;
}
