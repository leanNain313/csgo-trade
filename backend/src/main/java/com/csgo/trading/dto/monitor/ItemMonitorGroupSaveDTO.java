package com.csgo.trading.dto.monitor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 新建饰品监控分组的请求体。
 * <p>
 * 创建人由登录态写入，调用方不能指定用户。分组名称在当前用户下必须唯一。
 * </p>
 */
@Data
@Schema(description = "新建饰品监控分组的请求体")
public class ItemMonitorGroupSaveDTO {
    /** 分组名称，去首尾空格后不可为空，最长 64 字，将作为标签页标题 */
    @Schema(description = "分组名称，去首尾空格后不可为空，最长 64 字，将作为标签页标题", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "分组名称不能为空")
    @Size(max = 64, message = "分组名称不超过 64 字")
    private String groupName;
    /** 分组备注，可空，最长 500 字 */
    @Schema(description = "分组备注，可空，最长 500 字")
    @Size(max = 500, message = "备注不超过 500 字")
    private String remark;
}
