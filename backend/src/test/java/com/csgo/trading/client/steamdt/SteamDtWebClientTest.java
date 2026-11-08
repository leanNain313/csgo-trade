package com.csgo.trading.client.steamdt;

import com.csgo.trading.config.properties.SteamDtWebProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

class SteamDtWebClientTest {
    @Test
    void parsesCumulativeTurnoverAndStatistics() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        SteamDtWebProperties properties = new SteamDtWebProperties();
        properties.setBaseUrl("https://www.steamdt.test");
        properties.setSummaryPath("/summary");
        properties.setUserAgent("test-agent");
        SteamDtWebClient client = new SteamDtWebClient(restTemplate, properties, new ObjectMapper());

        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://www.steamdt.test/summary?timestamp=")))
                .andExpect(method(GET))
                .andExpect(header("User-Agent", "test-agent"))
                .andRespond(withSuccess("{\"success\":true,\"errorCode\":0,\"data\":{\"broadMarketIndex\":842.14,\"todayStatistics\":{\"turnover\":17860115.19,\"tradeAmountRatio\":-2.05}}}", MediaType.APPLICATION_JSON));

        SteamDtWebResponse response = client.fetchSummary();

        assertThat(response.data().path("broadMarketIndex").asDouble()).isEqualTo(842.14);
        assertThat(response.data().path("todayStatistics").path("turnover").asDouble()).isEqualTo(17860115.19);
        server.verify();
    }

    @Test
    void parsesKlineWhenErrorCodeIsZero() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        SteamDtWebProperties properties = new SteamDtWebProperties();
        properties.setBaseUrl("https://www.steamdt.test");
        properties.setKlinePath("/kline");
        properties.setAccessToken("token");
        properties.setDeviceId("device");
        properties.setUserAgent("test-agent");
        SteamDtWebClient client = new SteamDtWebClient(restTemplate, properties, new ObjectMapper());
        String body = "{\"success\":false,\"errorCode\":0,\"data\":[[\"1785167710\",899.98,896.49,900.22,896.46,\"1478137\",43773172.44]]}";
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://www.steamdt.test/kline?timestamp=")))
                .andExpect(method(POST))
                .andExpect(header("access-token", "token"))
                .andExpect(header("x-device-id", "device"))
                .andExpect(org.springframework.test.web.client.match.MockRestRequestMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("\"maxTime\":1785081310")))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
        SteamDtKlinePage page = client.fetchBroadKline(3, 1785081310L);
        assertThat(page.points()).hasSize(1);
        assertThat(page.points().get(0).getTime()).isEqualTo(1785167710000L);
        assertThat(page.points().get(0).getOpen()).isEqualByComparingTo("899.98");
        assertThat(page.points().get(0).getClose()).isEqualByComparingTo("896.49");
        assertThat(page.points().get(0).getHigh()).isEqualByComparingTo("900.22");
        assertThat(page.points().get(0).getLow()).isEqualByComparingTo("896.46");
        assertThat(page.points().get(0).getVolume()).isEqualTo(1478137L);
        assertThat(page.points().get(0).getTurnover()).isEqualByComparingTo("43773172.44");
        server.verify();
    }
}
