package com.csgo.trading.dto.monitor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 修改饰品监控分组的请求体。
 * <p>
 * 只能修改当前用户自己的分组。监控表不保存分组名，改名不会回写饰品记录。
 * </p>
 */
@Data
@Schema(description = "修改饰品监控分组的请求体")
public class ItemMonitorGroupUpdateDTO {
    /** 待修改分组的主键 ID */
    @Schema(description = "待修改分组的主键 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "分组ID不能为空")
    private Long id;
    /** 新的分组名称，去首尾空格后不可为空，同一用户下不可与其他分组重名 */
    @Schema(description = "新的分组名称，去首尾空格后不可为空，同一用户下不可与其他分组重名", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "分组名称不能为空")
    @Size(max = 64, message = "分组名称不超过 64 字")
    private String groupName;
    /** 新的备注；空白表示清空备注 */
    @Schema(description = "新的备注；空白表示清空备注")
    @Size(max = 500, message = "备注不超过 500 字")
    private String remark;
}
