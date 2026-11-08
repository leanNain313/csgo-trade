package com.csgo.trading.client.csqaqcrawl;

import com.csgo.trading.config.properties.CsqaqCrawlProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 本地爬取服务 HTTP 客户端。
 * 路由来自 {@code csqaq-crawl.routes}。K 线方法只解析业务码与点数，不落库。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CsqaqCrawlApiClient {

    private final CsqaqCrawlProperties properties;
    private final ObjectMapper objectMapper;
    private RestTemplate restTemplate;

    /**
     * 按配置超时创建独立 RestTemplate，避免占用官方 CSQAQ 的 10 秒客户端。
     */
    @PostConstruct
    public void init() {
        int timeoutMs = Math.max(1000, properties.getRequestTimeoutMs());
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.restTemplate = new RestTemplate(requestFactory);
    }

    /**
     * 健康检查。业务码非 200 时抛出异常，供队列策略把任务标为失败。
     */
    public void health() {
        probe(properties.healthUrl());
    }

    /**
     * 按监控配置中的完整地址探活，只校验业务码，不保存 K 线。
     * @param url 完整地址
     */
    public void probe(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("爬取服务探活地址为空");
        }
        CsqaqCrawlCallResult result = exchange(url);
        if (result.getCode() != 200) {
            throw new IllegalStateException("爬取服务探活失败: " + result.getMessage());
        }
    }

    /**
     * 全量 K 线。只返回摘要，不保存点位。
     * @param goodId 饰品 ID
     * @param plat 平台，爬取服务默认 2
     * @param periods 周期，如 1day
     * @param maxTime 游标，可空
     * @param since 起始毫秒，可空
     * @param maxPages 最大翻页
     * @param full 是否滑到 since
     * @return 业务码、说明与点数
     */
    public CsqaqCrawlCallResult fetchKline(Integer goodId, Integer plat, String periods, Long maxTime,
                                            Long since, Integer maxPages, Boolean full) {
        Map<String, Object> query = new LinkedHashMap<>();
        query.put("goodId", goodId);
        query.put("plat", plat);
        query.put("periods", periods);
        query.put("maxTime", maxTime);
        query.put("since", since);
        query.put("maxPages", maxPages != null ? maxPages : properties.getKlineMaxPages());
        query.put("full", full);
        return exchange(build(properties.klineUrl(), query));
    }

    /**
     * 差量 K 线。只返回摘要，不保存点位。
     * @param goodId 饰品 ID
     * @param plat 平台
     * @param periods 周期
     * @return 业务码、说明与点数
     */
    public CsqaqCrawlCallResult fetchKlineDelta(Integer goodId, Integer plat, String periods) {
        Map<String, Object> query = new LinkedHashMap<>();
        query.put("goodId", goodId);
        query.put("plat", plat);
        query.put("periods", periods);
        return exchange(build(properties.klineDeltaUrl(), query));
    }

    private String build(String url, Map<String, Object> query) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(url);
        query.forEach((key, value) -> {
            if (value != null) {
                builder.queryParam(key, value);
            }
        });
        return builder.build(true).toUriString();
    }

    private CsqaqCrawlCallResult exchange(String url) {
        log.info("爬取服务 HTTP 请求 method=GET url={}", url);
        try {
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, null, String.class);
            String body = response.getBody() == null ? "" : response.getBody();
            JsonNode root = objectMapper.readTree(body);
            CsqaqCrawlCallResult result = new CsqaqCrawlCallResult();
            result.setCode(root.path("code").asInt(-1));
            result.setMessage(root.path("message").asText(""));
            JsonNode points = root.path("data").path("points");
            result.setPoints(parsePoints(points));
            result.setPointCount(result.getPoints().size());
            log.info("爬取服务 HTTP 响应 url={} http={} code={} points={}",
                    url, response.getStatusCode().value(), result.getCode(), result.getPointCount());
            return result;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.warn("爬取服务 HTTP 异常 url={} error={}", url, e.getMessage());
            throw new IllegalStateException("调用爬取服务失败: " + e.getMessage(), e);
        }
    }

    /**
     * 把 data.points 解析成 K 线。对象点读 open/close/high/low；数组点按开高低收或开收高低识别。
     * @param points 上游点数组
     * @return 能识别时间和价格的点
     */
    private List<CsqaqKlinePoint> parsePoints(JsonNode points) {
        List<CsqaqKlinePoint> list = new ArrayList<>();
        if (points == null || !points.isArray()) {
            return list;
        }
        for (JsonNode node : points) {
            CsqaqKlinePoint point = node.isArray() ? parseArrayPoint(node) : parseObjectPoint(node);
            if (point != null && point.getTime() != null && point.getOpen() != null && point.getClose() != null
                    && point.getHigh() != null && point.getLow() != null) {
                list.add(point);
            }
        }
        return list;
    }

    private CsqaqKlinePoint parseObjectPoint(JsonNode node) {
        Long time = firstLong(node, "time", "t", "timestamp", "max_time", "date");
        BigDecimal open = firstDecimal(node, "open", "o", "openPrice", "open_price");
        BigDecimal close = firstDecimal(node, "close", "c", "closePrice", "close_price");
        BigDecimal high = firstDecimal(node, "high", "h", "highPrice", "high_price");
        BigDecimal low = firstDecimal(node, "low", "l", "lowPrice", "low_price");
        if (time == null || open == null || close == null || high == null || low == null) {
            return null;
        }
        CsqaqKlinePoint point = new CsqaqKlinePoint();
        point.setTime(time);
        point.setOpen(open);
        point.setClose(close);
        point.setHigh(high);
        point.setLow(low);
        point.setVolume(firstLong(node, "volume", "v", "vol"));
        point.setTurnover(firstDecimal(node, "turnover", "amount", "turnoverAmount"));
        return point;
    }

    /**
     * 数组至少 5 个数：时间、四个价格。最高价落在第二或第三个价格位时分别按开高低收、开收高低解释。
     */
    private CsqaqKlinePoint parseArrayPoint(JsonNode node) {
        if (!node.isArray() || node.size() < 5) {
            return null;
        }
        Long time = asLong(node.get(0));
        BigDecimal p1 = asDecimal(node.get(1));
        BigDecimal p2 = asDecimal(node.get(2));
        BigDecimal p3 = asDecimal(node.get(3));
        BigDecimal p4 = asDecimal(node.get(4));
        if (time == null || p1 == null || p2 == null || p3 == null || p4 == null) {
            return null;
        }
        CsqaqKlinePoint point = new CsqaqKlinePoint();
        point.setTime(time);
        BigDecimal max = p1.max(p2).max(p3).max(p4);
        if (p2.compareTo(max) == 0) {
            point.setOpen(p1);
            point.setHigh(p2);
            point.setLow(p3);
            point.setClose(p4);
        } else {
            point.setOpen(p1);
            point.setClose(p2);
            point.setHigh(p3);
            point.setLow(p4);
        }
        if (node.size() > 5) {
            point.setVolume(asLong(node.get(5)));
        }
        if (node.size() > 6) {
            point.setTurnover(asDecimal(node.get(6)));
        }
        return point;
    }

    private Long firstLong(JsonNode node, String... names) {
        for (String name : names) {
            Long value = asLong(node.get(name));
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private BigDecimal firstDecimal(JsonNode node, String... names) {
        for (String name : names) {
            BigDecimal value = asDecimal(node.get(name));
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private Long asLong(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        if (node.isNumber()) {
            return node.asLong();
        }
        String text = node.asText("").trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(text).longValue();
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private BigDecimal asDecimal(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        if (node.isNumber()) {
            return node.decimalValue();
        }
        String text = node.asText("").trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
