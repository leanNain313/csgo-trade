package com.csgo.trading.vo.system;

import lombok.Data;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 操作审计日志视图对象。
 * <p>
 * 将 {@link com.csgo.trading.entity.system.OperationLogEntity} 转换为前端可展示的格式，
 * 用于管理员查看系统操作记录、排查异常请求。
 * </p>
 */
@Data
@Schema(description = "操作审计日志视图对象")
public class OperationLogVO {
    /** 日志 ID */
    @Schema(description = "日志 ID")
    private Long id;
    /** 操作用户 ID */
    @Schema(description = "操作用户 ID")
    private Long userId;
    /** 操作用户名 */
    @Schema(description = "操作用户名")
    private String username;
    /** 操作描述 */
    @Schema(description = "操作描述")
    private String operation;
    /** 请求的 Controller 方法 */
    @Schema(description = "请求的 Controller 方法")
    private String method;
    /** 请求入参 JSON */
    @Schema(description = "请求入参 JSON")
    private String params;
    /** 响应结果摘要 */
    @Schema(description = "响应结果摘要")
    private String result;
    /** 客户端 IP 地址 */
    @Schema(description = "客户端 IP 地址")
    private String ip;
    /** IP 归属国家 */
    @Schema(description = "IP 归属国家")
    private String ipCountry;
    /** IP 归属省份/地区 */
    @Schema(description = "IP 归属省份/地区")
    private String ipRegion;
    /** IP 归属城市 */
    @Schema(description = "IP 归属城市")
    private String ipCity;
    /** IP 所属运营商 */
    @Schema(description = "IP 所属运营商")
    private String ipIsp;
    /** IP 归属地格式化文本 */
    @Schema(description = "IP 归属地格式化文本")
    private String ipLocation;
    /** 执行状态：SUCCESS / FAIL */
    @Schema(description = "执行状态：SUCCESS / FAIL")
    private String status;
    /** 失败时的错误信息 */
    @Schema(description = "失败时的错误信息")
    private String errorMsg;
    /** 接口执行耗时（毫秒） */
    @Schema(description = "接口执行耗时（毫秒）")
    private Long executionTime;
    /** 日志创建时间 */
    @Schema(description = "日志创建时间")
    private LocalDateTime createTime;
}
