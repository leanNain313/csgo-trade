package com.csgo.trading.dto.monitor;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 保存某个分组内监控饰品的展示顺序。
 * <p>
 * {@code ids} 是拖动后的完整顺序，靠前的排在列表前面。服务层把下标写成 sort_order，页面不展示这个值。
 * </p>
 */
@Data
@Schema(description = "保存某个分组内监控饰品的展示顺序")
public class ItemMonitorSortDTO {
    /** 分组 ID，必须属于当前登录用户 */
    @Schema(description = "分组 ID，必须属于当前登录用户", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "分组ID不能为空")
    private Long groupId;
    /** 拖动后的监控记录 ID，须覆盖该分组的全部饰品 */
    @Schema(description = "拖动后的监控记录 ID，须覆盖该分组的全部饰品", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "请提交饰品顺序")
    private List<Long> ids;
}
