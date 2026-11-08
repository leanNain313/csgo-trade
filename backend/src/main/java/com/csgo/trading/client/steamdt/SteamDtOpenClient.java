package com.csgo.trading.client.steamdt;

import cn.hutool.core.util.StrUtil;
import com.csgo.trading.client.common.BroadMarketClientException;
import com.csgo.trading.config.properties.SteamDtOpenProperties;
import com.csgo.trading.vo.market.CsqaqIndexQuoteVO;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * SteamDT 开放平台客户端。
 * <p>
 * 大盘最新指数为 GET {@code /open/cs2/broad/v1/index}。成功条件与 K 线一致：
 * {@code errorCode == 0} 且 {@code data} 为对象，不要求 {@code success} 为 true。
 * </p>
 */
@Component
@RequiredArgsConstructor
public class SteamDtOpenClient {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final RestTemplate restTemplate;
    private final SteamDtOpenProperties properties;
    private final ObjectMapper objectMapper;

    /**
     * 拉取大盘最新指数，并映射成页面指数卡片使用的行情视图。
     * 今日高低取历史点里与更新时间同一天的指数极值；没有历史点时用当前指数。
     * @return 指数行情
     */
    public CsqaqIndexQuoteVO fetchBroadIndex() {
        JsonNode data = requestIndex(indexUrl()).data();
        CsqaqIndexQuoteVO quote = new CsqaqIndexQuoteVO();
        quote.setName("大盘指数");
        quote.setNow(decimal(data.get("broadMarketIndex")));
        quote.setAmplitude(decimal(data.get("diffYesterday")));
        quote.setRate(decimal(data.get("diffYesterdayRatio")));
        Long updateTime = longNode(data.get("updateTime"));
        quote.setUpdatedAt(updateTime == null
                ? LocalDateTime.now(ZONE)
                : LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs(updateTime)), ZONE));
        fillTodayRange(quote, data.path("historyMarketIndexList"), updateTime);
        return quote;
    }

    /**
     * 按监控配置中的地址探活。不写缓存，成功条件与 {@link #fetchBroadIndex()} 相同。
     * @param url YAML 拼出的完整地址
     */
    public void probe(String url) {
        if (StrUtil.isBlank(url)) {
            throw new BroadMarketClientException("SteamDT 开放平台探活地址为空", null, "EMPTY_URL", null);
        }
        requestIndex(url);
    }

    private String indexUrl() {
        String base = StrUtil.removeSuffix(properties.getBaseUrl(), "/");
        String path = properties.getIndexPath();
        if (StrUtil.isBlank(path)) {
            path = "/open/cs2/broad/v1/index";
        }
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        return base + path;
    }

    private SteamDtWebResponse requestIndex(String url) {
        if (!properties.isEnabled()) {
            throw new BroadMarketClientException("SteamDT 开放平台接口已停用", null, "DISABLED", null);
        }
        if (StrUtil.isBlank(properties.getApiKey())) {
            throw new BroadMarketClientException("SteamDT 开放平台 API Key 未配置", null, "NO_API_KEY", null);
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set(HttpHeaders.USER_AGENT, properties.getUserAgent());
        headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey().trim());
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            String body = response.getBody() == null ? "" : response.getBody();
            JsonNode root = objectMapper.readTree(body);
            JsonNode data = root.path("data");
            if (root.path("errorCode").asInt(-1) != 0 || !data.isObject()) {
                throw new BroadMarketClientException(
                        root.path("errorMsg").asText("SteamDT 大盘指数接口返回失败"),
                        response.getStatusCode().value(),
                        root.path("errorCodeStr").asText(String.valueOf(root.path("errorCode").asInt(-1))),
                        body);
            }
            return new SteamDtWebResponse(response.getStatusCode().value(), body, data);
        } catch (BroadMarketClientException e) {
            throw e;
        } catch (HttpStatusCodeException e) {
            String body = e.getResponseBodyAsString(StandardCharsets.UTF_8);
            throw new BroadMarketClientException("SteamDT 大盘指数 HTTP " + e.getStatusCode().value(),
                    e.getStatusCode().value(), "HTTP_" + e.getStatusCode().value(), body, e);
        } catch (Exception e) {
            throw new BroadMarketClientException("调用 SteamDT 大盘指数接口失败: " + e.getMessage(),
                    null, "REQUEST_ERROR", null, e);
        }
    }

    /**
     * 用历史点计算更新日的最高、最低指数。点的第一项是时间，第二项是指数。
     */
    private void fillTodayRange(CsqaqIndexQuoteVO quote, JsonNode history, Long updateTime) {
        LocalDate day = updateTime == null
                ? LocalDate.now(ZONE)
                : Instant.ofEpochMilli(epochMs(updateTime)).atZone(ZONE).toLocalDate();
        BigDecimal high = quote.getNow();
        BigDecimal low = quote.getNow();
        if (history != null && history.isArray()) {
            for (JsonNode row : history) {
                if (row == null || !row.isArray() || row.size() < 2) {
                    continue;
                }
                Long time = longNode(row.get(0));
                BigDecimal index = decimal(row.get(1));
                if (time == null || index == null) {
                    continue;
                }
                LocalDate pointDay = Instant.ofEpochMilli(epochMs(time)).atZone(ZONE).toLocalDate();
                if (!pointDay.equals(day)) {
                    continue;
                }
                high = high == null ? index : high.max(index);
                low = low == null ? index : low.min(index);
            }
        }
        quote.setTodayHigh(high);
        quote.setTodayLow(low);
    }

    private long epochMs(Long raw) {
        return raw < 1_000_000_000_000L ? raw * 1000 : raw;
    }

    private Long longNode(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        if (node.isNumber()) {
            return node.longValue();
        }
        String text = node.asText();
        if (StrUtil.isBlank(text)) {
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
        if (StrUtil.isBlank(text)) {
            return null;
        }
        try {
            return node.isNumber() ? node.decimalValue() : new BigDecimal(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
