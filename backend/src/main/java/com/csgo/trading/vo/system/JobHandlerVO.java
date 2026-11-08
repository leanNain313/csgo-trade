package com.csgo.trading.vo.system;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 代码里已写好、尚未写入任务表的定时任务类型。
 * <p>
 * 管理页新增时只展示这些类型。选中后带出默认名称、说明和 Cron，确认后登记成一行任务。
 * </p>
 */
@Data
@Schema(description = "待登记的新定时任务类型")
public class JobHandlerVO {
    /** 类型编码，登记后作为任务标识 */
    @Schema(description = "任务类型编码")
    private String code;
    /** 默认任务名称 */
    @Schema(description = "默认任务名称")
    private String name;
    /** 默认说明 */
    @Schema(description = "默认说明")
    private String description;
    /** 默认 Cron，登记前可以修改 */
    @Schema(description = "默认 Cron")
    private String defaultCron;
}
