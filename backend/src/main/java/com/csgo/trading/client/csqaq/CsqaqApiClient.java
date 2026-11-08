package com.csgo.trading.client.csqaq;

import com.csgo.trading.client.common.BroadMarketClientException;
import com.csgo.trading.config.properties.CsqaqProperties;
import com.csgo.trading.util.LogPayloadUtil;
import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import com.csgo.trading.vo.market.CsqaqIndexQuoteVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.*;

/**
 * CSQAQ 第三方饰品数据平台 HTTP API 客户端。
 * 仅负责 HTTP 调用与响应解析；出站日志记录 method/url/请求体摘要/响应摘要（ApiToken 不明文打印）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CsqaqApiClient {

    private final RestTemplate restTemplate;
    private final CsqaqProperties properties;
    private final ObjectMapper objectMapper;

    /**
     * 获取 CSQAQ 大盘指数 K 线，保留原始 JSON 供同步日志使用。
     */
    public CsqaqBroadKlineResponse fetchBroadKline(Long indexId, String period) {
        if (indexId == null || indexId <= 0) {
            throw new IllegalArgumentException("CSQAQ 大盘指数 ID 无效");
        }
        if (period == null || period.isBlank()) {
            throw new IllegalArgumentException("CSQAQ K 线周期不能为空");
        }

        HttpHeaders headers = authHeaders(false);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        String url = properties.getBaseUrl() + "/api/v1/sub/kline?id=" + indexId + "&type=" + period;
        logRequest("GET", url, null);
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            String body = response.getBody() == null ? "" : response.getBody();
            logResponse("GET", url, response.getStatusCode().value(), body);
            JsonNode root = objectMapper.readTree(body);
            if (root.path("code").asInt(-1) != 200) {
                throw new BroadMarketClientException(
                        "CSQAQ K 线接口失败: " + root.path("msg").asText("未知错误"),
                        response.getStatusCode().value(),
                        root.path("code").asText("BUSINESS_ERROR"), body);
            }
            List<BroadMarketKlinePointVO> points = parseBroadKline(root.path("data"));
            return new CsqaqBroadKlineResponse(response.getStatusCode().value(), body, points);
        } catch (org.springframework.web.client.HttpStatusCodeException e) {
            logResponse("GET", url, e.getStatusCode().value(), e.getResponseBodyAsString());
            throw new BroadMarketClientException("CSQAQ K 线 HTTP " + e.getStatusCode().value(),
                    e.getStatusCode().value(), "HTTP_" + e.getStatusCode().value(),
                    e.getResponseBodyAsString(), e);
        } catch (BroadMarketClientException e) {
            throw e;
        } catch (Exception e) {
            log.warn("CSQAQ HTTP 异常 method=GET url={} error={}", url, e.getMessage());
            throw new IllegalStateException("调用 CSQAQ K 线接口失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取 CSQAQ 子指数详情（当前值、涨跌、今日高低）。
     */
    public CsqaqIndexQuoteVO fetchBroadIndexQuote(Long indexId) {
        if (indexId == null || indexId <= 0) {
            throw new IllegalArgumentException("CSQAQ 大盘指数 ID 无效");
        }
        HttpHeaders headers = authHeaders(false);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        String url = properties.getBaseUrl() + "/api/v1/sub_data?id=" + indexId + "&type=daily";
        logRequest("GET", url, null);
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            String body = response.getBody() == null ? "" : response.getBody();
            logResponse("GET", url, response.getStatusCode().value(), body);
            JsonNode root = objectMapper.readTree(body);
            if (root.path("code").asInt(-1) != 200) {
                throw new BroadMarketClientException(
                        "CSQAQ 指数详情失败: " + root.path("msg").asText("未知错误"),
                        response.getStatusCode().value(),
                        root.path("code").asText("BUSINESS_ERROR"), body);
            }
            JsonNode count = root.path("data").path("count");
            CsqaqIndexQuoteVO quote = new CsqaqIndexQuoteVO();
            quote.setName(text(count, "name"));
            quote.setNow(decimal(count, "now"));
            quote.setAmplitude(decimal(count, "amplitude"));
            quote.setRate(decimal(count, "rate"));
            quote.setTodayHigh(decimal(count, "max_value"));
            quote.setTodayLow(decimal(count, "min_value"));
            if (count.path("consecutive_days").isNumber()) {
                quote.setConsecutiveDays(count.path("consecutive_days").asInt());
            }
            quote.setUpdatedAt(java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Shanghai")));
            return quote;
        } catch (org.springframework.web.client.HttpStatusCodeException e) {
            logResponse("GET", url, e.getStatusCode().value(), e.getResponseBodyAsString());
            throw new BroadMarketClientException("CSQAQ 指数详情 HTTP " + e.getStatusCode().value(),
                    e.getStatusCode().value(), "HTTP_" + e.getStatusCode().value(),
                    e.getResponseBodyAsString(), e);
        } catch (BroadMarketClientException e) {
            throw e;
        } catch (Exception e) {
            log.warn("CSQAQ HTTP 异常 method=GET url={} error={}", url, e.getMessage());
            throw new IllegalStateException("调用 CSQAQ 指数详情失败: " + e.getMessage(), e);
        }
    }

    /**
     * 按 marketHashName 查询悠悠有品出售价。单次最多 50 个，超出直接拒绝，由调用方分批。
     */
    public Map<String, BigDecimal> fetchPricesByHashNames(List<String> hashNames) {
        Map<String, BigDecimal> result = new HashMap<>();
        if (hashNames == null || hashNames.isEmpty()) {
            return result;
        }
        if (hashNames.size() > 50) {
            throw new IllegalArgumentException("批量查询出售价格单次最多 50 条，当前 " + hashNames.size() + " 条");
        }

        HttpHeaders headers = authHeaders(true);
        Map<String, Object> body = Map.of("marketHashNameList", hashNames);
        String url = properties.getBaseUrl() + "/api/v1/goods/getPriceByMarketHashName";
        logRequest("POST", url, body);
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
            String respBody = response.getBody() == null ? "" : response.getBody();
            logResponse("POST", url, response.getStatusCode().value(), respBody);
            JsonNode root = objectMapper.readTree(respBody);
            if (root.path("code").asInt() != 200) {
                log.warn("CSQAQ价格接口异常: {}", root.path("msg").asText());
                return result;
            }
            JsonNode success = root.path("data").path("success");
            success.fields().forEachRemaining(entry -> {
                JsonNode item = entry.getValue();
                String hash = item.path("marketHashName").asText(entry.getKey());
                int yyypPrice = item.path("yyypSellPrice").asInt(0);
                result.put(hash, BigDecimal.valueOf(yyypPrice));
            });
        } catch (org.springframework.web.client.HttpClientErrorException.TooManyRequests e) {
            logResponse("POST", url, e.getStatusCode().value(), e.getResponseBodyAsString());
            throw e;
        } catch (Exception e) {
            log.error("调用CSQAQ价格接口失败 url={} error={}", url, e.getMessage(), e);
        }
        return result;
    }

    /**
     * 将当前服务器出口 IP 绑定到 ApiToken 白名单。
     */
    public Map<String, Object> bindLocalIp() {
        HttpHeaders headers = authHeaders(false);
        String url = properties.getBaseUrl() + "/api/v1/sys/bind_local_ip";
        logRequest("POST", url, null);
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.POST, new HttpEntity<>(headers), String.class);
            String respBody = response.getBody() == null ? "" : response.getBody();
            logResponse("POST", url, response.getStatusCode().value(), respBody);
            JsonNode root = objectMapper.readTree(respBody);
            Map<String, Object> result = new HashMap<>();
            result.put("code", root.path("code").asInt());
            result.put("msg", root.path("msg").asText());
            result.put("data", root.path("data").asText());
            return result;
        } catch (Exception e) {
            log.error("绑定 CSQAQ 白名单 IP 失败 url={} error={}", url, e.getMessage(), e);
            throw new RuntimeException("绑定白名单 IP 失败: " + e.getMessage());
        }
    }

    /**
     * 根据 CSQAQ goodId 查询饰品详情并提取图片 URL。
     */
    public String fetchGoodImage(Integer goodId) {
        if (goodId == null) {
            return null;
        }
        HttpHeaders headers = authHeaders(false);
        String url = properties.getBaseUrl() + "/api/v1/info/good?id=" + goodId;
        logRequest("GET", url, null);
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            String respBody = response.getBody() == null ? "" : response.getBody();
            logResponse("GET", url, response.getStatusCode().value(), respBody);
            JsonNode root = objectMapper.readTree(respBody);
            if (root.path("code").asInt() != 200) {
                log.warn("CSQAQ饰品详情异常 goodId={}: {}", goodId, root.path("msg").asText());
                return null;
            }
            JsonNode imgNode = root.path("data").path("goods_info").path("img");
            if (imgNode.isMissingNode() || imgNode.isNull()) {
                return null;
            }
            String img = imgNode.asText().trim();
            return img.isBlank() ? null : img;
        } catch (org.springframework.web.client.HttpClientErrorException.TooManyRequests e) {
            logResponse("GET", url, e.getStatusCode().value(), e.getResponseBodyAsString());
            log.warn("CSQAQ 图片接口限流 goodId={}", goodId);
            throw new CsqaqRateLimitException(goodId);
        } catch (Exception e) {
            log.warn("获取 CSQAQ 饰品图片失败 goodId={} error={}", goodId, e.getMessage());
            return null;
        }
    }

    /**
     * 按配置地址探活，只校验业务 code 为 200，不解析行情、不写库。
     * @param url 完整探活地址
     */
    public void probe(String url) {
        probe(url, "GET", null);
    }

    /**
     * 按配置的方法和地址探活。POST 且带 JSON 体时按 JSON 提交。
     * @param url 完整探活地址
     * @param method GET 或 POST
     * @param jsonBody POST 体，可空
     */
    public void probe(String url, String method, String jsonBody) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("CSQAQ 探活地址为空");
        }
        boolean post = "POST".equalsIgnoreCase(method);
        boolean json = post && jsonBody != null && !jsonBody.isBlank();
        HttpHeaders headers = authHeaders(json);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        HttpMethod httpMethod = post ? HttpMethod.POST : HttpMethod.GET;
        HttpEntity<?> entity = json ? new HttpEntity<>(jsonBody, headers) : new HttpEntity<>(headers);
        logRequest(httpMethod.name(), url, json ? jsonBody : null);
        try {
            ResponseEntity<String> response = restTemplate.exchange(url, httpMethod, entity, String.class);
            String body = response.getBody() == null ? "" : response.getBody();
            logResponse(httpMethod.name(), url, response.getStatusCode().value(), body);
            JsonNode root = objectMapper.readTree(body);
            if (root.path("code").asInt(-1) != 200) {
                String msg = root.path("msg").asText("");
                if (msg.isBlank()) {
                    msg = root.path("message").asText("未知错误");
                }
                throw new IllegalStateException("CSQAQ 探活失败: " + msg);
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.warn("CSQAQ 探活异常 url={} error={}", url, e.getMessage());
            throw new IllegalStateException("CSQAQ 探活失败: " + e.getMessage(), e);
        }
    }

    /**
     * 调用 CSQAQ 全量饰品 ID 同步接口。
     */
    public Map<String, Object> fetchAllGoodsId() {
        HttpHeaders headers = authHeaders(false);
        String url = properties.getBaseUrl() + "/api/v1/goods/get_all_goods_id";
        logRequest("POST", url, null);
        ResponseEntity<String> response = restTemplate.exchange(
                url, HttpMethod.POST, new HttpEntity<>(headers), String.class);
        String respBody = response.getBody() == null ? "" : response.getBody();
        logResponse("POST", url, response.getStatusCode().value(), respBody);
        Map<String, Object> result = new HashMap<>();
        result.put("message", "请使用本地JSON导入，API全量同步受5分钟频率限制");
        result.put("response", respBody);
        return result;
    }

    private HttpHeaders authHeaders(boolean jsonContent) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("ApiToken", properties.getApiToken());
        if (jsonContent) {
            headers.setContentType(MediaType.APPLICATION_JSON);
        }
        return headers;
    }

    private void logRequest(String method, String url, Object body) {
        log.info("CSQAQ HTTP 请求 method={} url={} apiToken=已设置 body={}",
                method, url, body == null ? null : LogPayloadUtil.toLogJson(body));
    }

    private void logResponse(String method, String url, int httpStatus, String body) {
        String code = null;
        String msg = null;
        try {
            if (body != null && !body.isBlank()) {
                JsonNode root = objectMapper.readTree(body);
                if (root.has("code")) {
                    code = root.path("code").asText();
                }
                if (root.has("msg")) {
                    msg = root.path("msg").asText();
                }
            }
        } catch (Exception ignored) {
            // 非 JSON 响应忽略业务码解析
        }
        log.info("CSQAQ HTTP 响应 method={} url={} httpStatus={} bizCode={} bizMsg={} body={}",
                method, url, httpStatus, code, msg, LogPayloadUtil.sanitizeText(body));
    }

    private String text(JsonNode parent, String field) {
        JsonNode node = parent.get(field);
        if (node == null || node.isNull()) {
            return null;
        }
        String value = node.asText();
        return value == null || value.isBlank() ? null : value;
    }

    private List<BroadMarketKlinePointVO> parseBroadKline(JsonNode data) {
        if (!data.isArray()) {
            return List.of();
        }
        List<BroadMarketKlinePointVO> points = new ArrayList<>();
        for (JsonNode item : data) {
            if (!item.isObject()) {
                continue;
            }
            String timeText = item.path("t").asText("");
            if (timeText.isBlank()) {
                continue;
            }
            BroadMarketKlinePointVO point = new BroadMarketKlinePointVO();
            point.setTime(Long.parseLong(timeText));
            point.setOpen(decimal(item, "o"));
            point.setClose(decimal(item, "c"));
            point.setHigh(decimal(item, "h"));
            point.setLow(decimal(item, "l"));
            point.setVolume(item.path("v").isNumber() ? item.path("v").asLong() : null);
            if (point.getOpen() != null && point.getClose() != null
                    && point.getHigh() != null && point.getLow() != null) {
                points.add(point);
            }
        }
        return points;
    }

    private BigDecimal decimal(JsonNode parent, String field) {
        JsonNode node = parent.get(field);
        if (node == null || node.isNull()) {
            return null;
        }
        try {
            return node.isNumber() ? node.decimalValue() : new BigDecimal(node.asText());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
