package com.csgo.trading.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 大盘同步与查询的通用配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "broad-market")
public class BroadMarketProperties {
    /** 原始响应 JSON 的保留天数，日志本身和结构化数据不受影响。 */
    private int rawPayloadRetentionDays = 180;
    /** K 线接口单次滑动窗口默认条数 */
    private int klineWindowSize = 300;
    /** K 线接口单次窗口最大条数 */
    private int klineWindowMaxSize = 1000;
}
