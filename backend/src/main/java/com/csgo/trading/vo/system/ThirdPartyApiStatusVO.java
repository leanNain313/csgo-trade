package com.csgo.trading.vo.system;

import lombok.Data;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 第三方接口监控页一行。字段与配置路由及最近探活结果对应，不返回数据库主键。
 */
@Data
@Schema(description = "第三方接口监控页一行")
public class ThirdPartyApiStatusVO {
    /** 接口编码 */
    @Schema(description = "接口编码")
    private String code;
    /** 平台类型，用于筛选 */
    @Schema(description = "平台类型，用于筛选")
    private String type;
    /** 类型中文名 */
    @Schema(description = "类型中文名")
    private String typeName;
    /** 接口名称 */
    @Schema(description = "接口名称")
    private String name;
    /** 探活地址 */
    @Schema(description = "探活地址")
    private String targetUrl;
    /** UP / DOWN / UNKNOWN */
    @Schema(description = "UP / DOWN / UNKNOWN")
    private String status;
    /** 是否开启探活。关闭后定时任务和手动测试都不再请求该接口。 */
    @Schema(description = "是否开启探活")
    private Boolean enabled;
    /** 耗时毫秒，未探活时为空 */
    @Schema(description = "耗时毫秒，未探活时为空")
    private Long latencyMs;
    /** 最近说明 */
    @Schema(description = "最近说明")
    private String message;
    /** 最近探查时间 */
    @Schema(description = "最近探查时间")
    private LocalDateTime checkedAt;
}
