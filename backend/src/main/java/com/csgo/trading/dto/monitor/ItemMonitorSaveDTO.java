package com.csgo.trading.dto.monitor;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 向监控分组加入一件饰品的请求体。
 * <p>
 * 前端只提交分组和目录 {@code goodId}。中文名、英文名、图片、磨损由服务层
 * 从 {@code market_item} 拷贝，不接受调用方自行填写，避免快照与目录不一致。
 * </p>
 */
@Data
@Schema(description = "向监控分组加入一件饰品的请求体")
public class ItemMonitorSaveDTO {
    /** 目标分组 ID，必须属于当前登录用户 */
    @Schema(description = "目标分组 ID，必须属于当前登录用户", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "分组ID不能为空")
    private Long groupId;
    /** CSQAQ 饰品 good_id，必须是已启用的市场目录条目 */
    @Schema(description = "CSQAQ 饰品 good_id，必须是已启用的市场目录条目", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "饰品不能为空")
    private Integer goodId;
    /** 加入时的备注，可空，最长 500 字 */
    @Schema(description = "加入时的备注，可空，最长 500 字")
    @Size(max = 500, message = "备注不超过 500 字")
    private String remark;
}
