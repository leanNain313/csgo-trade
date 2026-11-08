package com.csgo.trading.entity.market;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 大盘外部请求同步日志实体，对应表 {@code broad_market_sync_log}。
 * <p>
 * 记录 SteamDT/CSQAQ 等请求的成败、耗时、可选原始响应及摘要哈希，供状态条与排障使用。
 * 原始 {@code payloadJson} 会按策略定期清空以控制体积。
 * </p>
 */
@Data
@TableName("broad_market_sync_log")
public class BroadMarketSyncLog {
    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 数据源：STEAMDT_WEB / CSQAQ 等 */
    private String source;
    /** 数据集：SUMMARY / KLINE 等 */
    private String dataset;
    /** 周期（K 线场景），非周期数据集可空 */
    private String period;
    /** 请求 URL */
    private String requestUrl;
    /** 请求参数摘要或查询串 */
    private String requestParams;
    /** 请求开始时间 */
    private LocalDateTime requestedAt;
    /** 请求结束时间 */
    private LocalDateTime finishedAt;
    /** HTTP 状态码 */
    private Integer httpStatus;
    /** 是否成功：1 成功，0 失败 */
    private Integer success;
    /** 业务/客户端错误码 */
    private String errorCode;
    /** 错误信息 */
    private String errorMessage;
    /** 响应体 SHA-256 十六进制摘要 */
    private String payloadHash;
    /** 原始响应 JSON（可被定期清空） */
    private String payloadJson;
    /** 解析入库行数 */
    private Integer rowCount;
    /** 创建时间 */
    private LocalDateTime createTime;
}
