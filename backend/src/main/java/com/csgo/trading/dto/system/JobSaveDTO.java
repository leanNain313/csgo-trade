package com.csgo.trading.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 登记一种新定时任务的请求体。
 * <p>
 * {@link #handler} 必须是代码里已实现、且任务表里还没有的类型编码。名称、说明和 Cron 在登记时写入任务表，之后按这行调度。
 * </p>
 */
@Data
@Schema(description = "登记新的定时任务类型")
public class JobSaveDTO {
    /** 任务名称 */
    @Schema(description = "任务名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请填写任务名称")
    @Size(max = 100, message = "任务名称不能超过 100 字")
    private String jobName;
    /** 任务说明，可空 */
    @Schema(description = "任务说明")
    @Size(max = 500, message = "任务说明不能超过 500 字")
    private String description;
    /** 新任务类型编码，对应刚开发完的执行代码 */
    @Schema(description = "新任务类型编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请选择要登记的新任务类型")
    @Size(max = 64, message = "任务类型编码过长")
    private String handler;
    /** Cron 表达式 */
    @Schema(description = "Cron 表达式", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请填写 Cron")
    @Size(max = 64, message = "Cron 不能超过 64 字")
    private String cron;
    /** 是否启用，空则启用 */
    @Schema(description = "是否启用")
    private Boolean enabled;
}
