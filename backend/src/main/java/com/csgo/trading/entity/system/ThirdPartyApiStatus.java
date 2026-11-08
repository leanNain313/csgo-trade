package com.csgo.trading.entity.system;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 第三方接口配置与最近一次探活结果，对应表 {@code third_party_api_status}。
 * 路由字段来自数据库，本表同时保存状态、耗时和说明。
 */
@Data
@TableName("third_party_api_status")
public class ThirdPartyApiStatus {
    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 接口编码，与配置 probes.code 一致 */
    private String code;
    /** 展示名称 */
    private String name;
    /** 平台类型，如 CSQAQ、STEAMDT、CSQAQ_CRAWL */
    private String type;
    /** 类型中文名 */
    private String typeName;
    /** DIRECT 直连，CRAWL_QUEUE 走爬取队列 */
    private String mode;
    /** GET 或 POST */
    private String httpMethod;
    /** 接口根地址 */
    private String baseUrl;
    /** 路径 */
    private String path;
    /** 查询串，不含问号 */
    private String queryString;
    /** POST JSON 请求体 */
    private String body;
    /** 监控页展示顺序 */
    private Integer sortOrder;
    /** 实际探活地址 */
    private String targetUrl;
    /** UP 可用 / DOWN 不可用 / UNKNOWN 尚未探活 */
    private String status;
    /** 是否参与探活。true 开启定时探活和手动测试，false 关闭。 */
    private Boolean enabled;
    /** 最近一次耗时，毫秒 */
    private Long latencyMs;
    /** 最近一次说明 */
    private String message;
    /** 最近探查时间 */
    private LocalDateTime checkedAt;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
