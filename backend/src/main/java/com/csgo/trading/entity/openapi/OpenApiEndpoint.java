package com.csgo.trading.entity.openapi;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 开放平台接口，对应表 {@code open_api_endpoint}。
 * <p>
 * 一行表示一个对外接口。唯一标识是 {@code path}，不使用数字主键做对外身份。
 * {@code OPEN} 才允许外部调用；限流按令牌和路径单独计数。文档字段给管理端和开放文档接口使用。
 * </p>
 */
@Data
@TableName("open_api_endpoint")
public class OpenApiEndpoint {
    /** 开放，外部可以调用 */
    public static final String OPEN = "OPEN";
    /** 关闭，外部调用直接拒绝 */
    public static final String CLOSED = "CLOSED";
    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 开放接口唯一路径，如 {@code /api/open/broad-market/kline} */
    private String path;
    /** HTTP 方法，文档展示用，当前内置接口都是 GET */
    private String httpMethod;
    /** 接口名称，调用日志的 apiName 使用该值 */
    private String name;
    /** 一句话说明 */
    private String summary;
    /** 接口说明，可含调用约定和示例 */
    private String description;
    /** 请求参数文档，JSON 数组，元素含 name、in、type、required、description */
    private String paramDoc;
    /** 响应说明 */
    private String responseDoc;
    /** {@link #OPEN} 或 {@link #CLOSED} */
    private String status;
    /** 每个令牌每分钟可调用次数 */
    private Integer rateLimitPerMinute;
    /** 列表和文档排序，小的在前 */
    private Integer sortOrder;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
