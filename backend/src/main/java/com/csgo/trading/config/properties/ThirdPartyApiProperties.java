package com.csgo.trading.config.properties;

import cn.hutool.core.util.StrUtil;
import com.csgo.trading.config.thirdparty.ThirdPartyApiCatalog;
import com.csgo.trading.util.ApiRouteUtil;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 第三方接口探活清单。启动时由 {@link ThirdPartyApiCatalog} 从数据库装入，监控页与探活请求共用这一份路由。
 */
@Data
@Component
@ConfigurationProperties(prefix = "third-party-api")
public class ThirdPartyApiProperties {

    /** 直连 HTTP 探活，不进入爬取队列。 */
    public static final String MODE_DIRECT = "DIRECT";
    /** 探活任务进入爬取服务队列，由消费者按 2 秒限流执行。 */
    public static final String MODE_CRAWL_QUEUE = "CRAWL_QUEUE";
    /** 官方 CSQAQ 平台类型，同一类型下可配置多个接口。 */
    public static final String TYPE_CSQAQ = "CSQAQ";
    /** SteamDT 平台类型。 */
    public static final String TYPE_STEAMDT = "STEAMDT";
    /** 本地爬取服务类型。 */
    public static final String TYPE_CSQAQ_CRAWL = "CSQAQ_CRAWL";
    /** 入队参数：要探活的接口编码。 */
    public static final String PARAM_CODE = "code";

    /** 探活目标列表，顺序即监控页展示顺序。 */
    private List<Probe> probes = new ArrayList<>();

    /**
     * 按编码查找探活项。
     * @param code 接口编码
     * @return 配置项；不存在返回 null
     */
    public Probe find(String code) {
        if (code == null || probes == null) {
            return null;
        }
        for (Probe probe : probes) {
            if (probe != null && code.equals(probe.getCode())) {
                return probe;
            }
        }
        return null;
    }

    /**
     * 单条第三方接口路由。
     */
    @Data
    public static class Probe {
        /** 接口编码，同一类型下每个接口各一条，如 STEAMDT_BROAD_INDEX。 */
        private String code;
        /** 平台类型，供监控页筛选，如 CSQAQ、STEAMDT、CSQAQ_CRAWL。 */
        private String type;
        /** 类型中文名。 */
        private String typeName;
        /** 接口名称。 */
        private String name;
        /** DIRECT 直连，CRAWL_QUEUE 走爬取队列。 */
        private String mode;
        /** GET 或 POST，空则按 GET。 */
        private String method;
        /** POST 请求体，JSON 字符串；GET 不使用。 */
        private String body;
        /** 接口根地址。 */
        private String baseUrl;
        /** 路径。 */
        private String path;
        /** 查询串，不含问号。 */
        private String query;

        /**
         * 监控页与直连探活使用的完整地址。
         * @return 拼接后的 URL
         */
        public String targetUrl() {
            return ApiRouteUtil.join(baseUrl, path, query);
        }

        /**
         * @return 是否进入爬取队列
         */
        public boolean crawlQueue() {
            return MODE_CRAWL_QUEUE.equalsIgnoreCase(mode);
        }

        /**
         * @return 实际 HTTP 方法，未配置时为 GET
         */
        public String httpMethod() {
            return StrUtil.blankToDefault(method, "GET").trim().toUpperCase();
        }
    }
}
