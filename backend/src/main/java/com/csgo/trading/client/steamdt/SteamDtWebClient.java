package com.csgo.trading.client.steamdt;

import com.csgo.trading.client.common.BroadMarketClientException;
import com.csgo.trading.config.properties.SteamDtWebProperties;
import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SteamDT 网页端客户端，不携带开放平台 API Key。
 * <p>
 * 统计摘要只带 User-Agent。大盘 K 线额外带配置中的 access-token 与设备头。
 * </p>
 */
@Component
@RequiredArgsConstructor
public class SteamDtWebClient {
    private final RestTemplate restTemplate;
    private final SteamDtWebProperties properties;
    private final ObjectMapper objectMapper;

    public SteamDtWebResponse fetchSummary() {
        if (!properties.isEnabled()) {
            throw new BroadMarketClientException("SteamDT 网页统计接口已停用", null, "DISABLED", null);
        }
        String url = properties.getBaseUrl() + properties.getSummaryPath()
                + "?timestamp=" + Instant.now().toEpochMilli();
        return requestSummary(url);
    }

    /**
     * 按监控配置中的地址探活。不入库，成功条件与 {@link #fetchSummary()} 相同。
     * @param url YAML 中的完整地址，缺少 timestamp 时自动补上
     * @return 网页统计响应
     */
    public SteamDtWebResponse probe(String url) {
        if (!properties.isEnabled()) {
            throw new BroadMarketClientException("SteamDT 网页统计接口已停用", null, "DISABLED", null);
        }
        if (url == null || url.isBlank()) {
            throw new BroadMarketClientException("SteamDT 探活地址为空", null, "EMPTY_URL", null);
        }
        String target = url;
        if (!target.contains("timestamp=")) {
            target = target + (target.contains("?") ? "&" : "?") + "timestamp=" + Instant.now().toEpochMilli();
        }
        return requestSummary(target);
    }

    /**
     * 拉取一页大盘 K 线。
     * <p>
     * 查询参数与请求体中的 timestamp 都是当前毫秒。{@code maxTimeSeconds} 为空时不传 maxTime，对应最新一页；
     * 翻更早的数据时传入上一页最早一根的秒级时间戳。数组顺序为时间、开、收、高、低、量、额。
     * {@code errorCode == 0} 且 data 为数组即成功，不要求 success 为 true。
     * </p>
     * @param klineType 1 时 K、2 日 K、3 周 K
     * @param maxTimeSeconds 本页上界（秒），可空
     * @return 单页解析结果
     */
    public SteamDtKlinePage fetchBroadKline(int klineType, Long maxTimeSeconds) {
        if (!properties.isEnabled()) {
            throw new BroadMarketClientException("SteamDT 网页接口已停用", null, "DISABLED", null);
        }
        if (properties.getAccessToken() == null || properties.getAccessToken().isBlank()) {
            throw new BroadMarketClientException("SteamDT access-token 未配置", null, "NO_TOKEN", null);
        }
        long now = Instant.now().toEpochMilli();
        String url = properties.getBaseUrl() + properties.getKlinePath() + "?timestamp=" + now;
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "BROAD");
        payload.put("klineType", klineType);
        payload.put("typeVal", "");
        payload.put("platform", "ALL");
        if (maxTimeSeconds != null) {
            payload.put("maxTime", maxTimeSeconds);
        }
        payload.put("timestamp", String.valueOf(now));
        HttpHeaders headers = klineHeaders();
        try {
            String json = objectMapper.writeValueAsString(payload);
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.POST, new HttpEntity<>(json, headers), String.class);
            String body = response.getBody() == null ? "" : response.getBody();
            JsonNode root = objectMapper.readTree(body);
            JsonNode data = root.path("data");
            if (root.path("errorCode").asInt(-1) != 0 || !data.isArray()) {
                throw new BroadMarketClientException(
                        root.path("errorMsg").asText("SteamDT K 线接口返回失败"),
                        response.getStatusCode().value(),
                        root.path("errorCodeStr").asText(String.valueOf(root.path("errorCode").asInt(-1))),
                        body);
            }
            return new SteamDtKlinePage(response.getStatusCode().value(), body, parseBars(data));
        } catch (BroadMarketClientException e) {
            throw e;
        } catch (HttpStatusCodeException e) {
            String body = e.getResponseBodyAsString(StandardCharsets.UTF_8);
            throw new BroadMarketClientException("SteamDT K 线 HTTP " + e.getStatusCode().value(),
                    e.getStatusCode().value(), "HTTP_" + e.getStatusCode().value(), body, e);
        } catch (Exception e) {
            throw new BroadMarketClientException("调用 SteamDT K 线接口失败: " + e.getMessage(),
                    null, "REQUEST_ERROR", null, e);
        }
    }

    private HttpHeaders klineHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set(HttpHeaders.USER_AGENT, properties.getUserAgent());
        headers.set(HttpHeaders.ORIGIN, properties.getOrigin());
        headers.set(HttpHeaders.REFERER, properties.getReferer());
        headers.set("language", properties.getLanguage());
        headers.set("x-device-id", properties.getDeviceId() == null ? "" : properties.getDeviceId());
        headers.set("x-currency", properties.getCurrency());
        headers.set("access-token", properties.getAccessToken());
        headers.set("x-app-version", properties.getAppVersion());
        headers.set("x-device", properties.getDevice());
        return headers;
    }

    private List<BroadMarketKlinePointVO> parseBars(JsonNode data) {
        List<BroadMarketKlinePointVO> points = new ArrayList<>();
        for (JsonNode row : data) {
            BroadMarketKlinePointVO point = parseBar(row);
            if (point != null) {
                points.add(point);
            }
        }
        return points;
    }

    /**
     * 单根顺序：秒级时间戳、开、收、高、低、成交量、成交额。
     * 高价必须不小于开收、低价必须不大于开收，否则丢弃该根。
     */
    private BroadMarketKlinePointVO parseBar(JsonNode row) {
        if (row == null || !row.isArray() || row.size() < 5) {
            return null;
        }
        Long time = epochMs(row.get(0));
        BigDecimal open = decimal(row.get(1));
        BigDecimal close = decimal(row.get(2));
        BigDecimal high = decimal(row.get(3));
        BigDecimal low = decimal(row.get(4));
        if (time == null || open == null || close == null || high == null || low == null) {
            return null;
        }
        if (high.compareTo(open.max(close)) < 0 || low.compareTo(open.min(close)) > 0) {
            return null;
        }
        BroadMarketKlinePointVO point = new BroadMarketKlinePointVO();
        point.setTime(time);
        point.setOpen(open);
        point.setClose(close);
        point.setHigh(high);
        point.setLow(low);
        if (row.size() > 5) {
            point.setVolume(longNode(row.get(5)));
        }
        if (row.size() > 6) {
            point.setTurnover(decimal(row.get(6)));
        }
        return point;
    }

    private Long epochMs(JsonNode node) {
        Long raw = longNode(node);
        if (raw == null) {
            return null;
        }
        return raw < 1_000_000_000_000L ? raw * 1000 : raw;
    }

    private Long longNode(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        String text = node.asText();
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(text).longValue();
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private BigDecimal decimal(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        String text = node.asText();
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return node.isNumber() ? node.decimalValue() : new BigDecimal(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private SteamDtWebResponse requestSummary(String url) {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set(HttpHeaders.USER_AGENT, properties.getUserAgent());
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            String body = response.getBody() == null ? "" : response.getBody();
            JsonNode root = objectMapper.readTree(body);
            if (!root.path("success").asBoolean(false) || root.path("errorCode").asInt(-1) != 0) {
                throw new BroadMarketClientException(
                        root.path("errorMsg").asText("SteamDT 统计接口返回失败"),
                        response.getStatusCode().value(),
                        root.path("errorCodeStr").asText(String.valueOf(root.path("errorCode").asInt(-1))),
                        body);
            }
            return new SteamDtWebResponse(response.getStatusCode().value(), body, root.path("data"));
        } catch (BroadMarketClientException e) {
            throw e;
        } catch (HttpStatusCodeException e) {
            String body = e.getResponseBodyAsString(StandardCharsets.UTF_8);
            throw new BroadMarketClientException("SteamDT HTTP " + e.getStatusCode().value(),
                    e.getStatusCode().value(), "HTTP_" + e.getStatusCode().value(), body, e);
        } catch (Exception e) {
            throw new BroadMarketClientException("调用 SteamDT 网页统计接口失败: " + e.getMessage(),
                    null, "REQUEST_ERROR", null, e);
        }
    }
}
