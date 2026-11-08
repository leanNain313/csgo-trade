package com.csgo.trading.client.csqaq;

import com.csgo.trading.config.properties.CsqaqProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CsqaqApiClientTest {
    @Test
    void parsesMillisecondsAndCandlestickFields() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        CsqaqProperties properties = new CsqaqProperties();
        properties.setApiToken("test-token");
        properties.setBaseUrl("https://api.csqaq.test");
        CsqaqApiClient client = new CsqaqApiClient(restTemplate, properties, new ObjectMapper());

        server.expect(requestTo("https://api.csqaq.test/api/v1/sub/kline?id=1&type=1day"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("ApiToken", "test-token"))
                .andRespond(withSuccess("{\"code\":200,\"msg\":\"Success\",\"data\":[{\"t\":\"1700150400000\",\"o\":1402.74,\"c\":1385.55,\"h\":1402.74,\"l\":1385.55,\"v\":0}]}", MediaType.APPLICATION_JSON));

        CsqaqBroadKlineResponse response = client.fetchBroadKline(1L, "1day");

        assertThat(response.getPoints()).hasSize(1);
        assertThat(response.getPoints().get(0).getTime()).isEqualTo(1700150400000L);
        assertThat(response.getPoints().get(0).getOpen()).isEqualByComparingTo("1402.74");
        assertThat(response.getPoints().get(0).getVolume()).isZero();
        server.verify();
    }
}
