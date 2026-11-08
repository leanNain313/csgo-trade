package com.csgo.trading.dto.monitor;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 修改一条饰品监控记录的请求体。
 * <p>
 * 当前只允许改备注。饰品快照（名称、图片、磨损）与所属分组不在此接口变更，
 * 避免用户改写从目录拷贝来的冗余字段。
 * </p>
 */
@Data
@Schema(description = "修改一条饰品监控记录的请求体")
public class ItemMonitorUpdateDTO {
    /** 待修改监控记录的主键 ID，必须属于当前登录用户 */
    @Schema(description = "待修改监控记录的主键 ID，必须属于当前登录用户", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "监控记录ID不能为空")
    private Long id;
    /** 新备注；空白表示清空 */
    @Schema(description = "新备注；空白表示清空")
    @Size(max = 500, message = "备注不超过 500 字")
    private String remark;
}
