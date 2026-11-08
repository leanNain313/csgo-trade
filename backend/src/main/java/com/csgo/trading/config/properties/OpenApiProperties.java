package com.csgo.trading.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 开放平台入站配置。
 * <p>
 * 绑定 {@code open-api} 前缀：调用方携带的请求头名称、新登记接口的默认每分钟限流，
 * 以及单次 K 线最多返回的根数、审计参数的最大长度。
 * 已入库接口的限流以接口表为准，修改后下一笔调用按新额度建桶。
 * </p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "open-api")
public class OpenApiProperties {
    /** 外部调用携带令牌的请求头，默认 {@code X-Open-Token} */
    private String headerName = "X-Open-Token";
    /** 新登记开放接口的默认每分钟限流。已入库接口以接口表为准，改此项不会改旧记录 */
    private int rateLimitPerMinute = 60;
    /** 单次日期区间最多返回的 K 线根数，超出则拒绝而不是截断 */
    private int maxPoints = 2000;
    /** 写入调用日志的请求参数最大字符数 */
    private int paramMaxLength = 2000;
}
