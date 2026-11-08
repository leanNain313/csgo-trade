package com.csgo.trading.client.steamdt;

import com.csgo.trading.config.properties.SteamDtOpenProperties;
import com.csgo.trading.vo.market.CsqaqIndexQuoteVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SteamDtOpenClientTest {
    @Test
    void parsesBroadIndexAndTodayRange() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        SteamDtOpenProperties properties = new SteamDtOpenProperties();
        properties.setBaseUrl("https://open.steamdt.test");
        properties.setIndexPath("/open/cs2/broad/v1/index");
        properties.setApiKey("test-key");
        SteamDtOpenClient client = new SteamDtOpenClient(restTemplate, properties, new ObjectMapper());
        String body = "{\"success\":true,\"errorCode\":0,\"data\":{"
                + "\"broadMarketIndex\":1200.5,"
                + "\"updateTime\":1761321600,"
                + "\"diffYesterday\":-3.2,"
                + "\"diffYesterdayRatio\":-0.26,"
                + "\"historyMarketIndexList\":[[1761321600,1190.1],[1761325200,1205.8],[1761235200,1180]]"
                + "}}";
        server.expect(requestTo("https://open.steamdt.test/open/cs2/broad/v1/index"))
                .andExpect(method(GET))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
        CsqaqIndexQuoteVO quote = client.fetchBroadIndex();
        assertThat(quote.getNow()).isEqualByComparingTo("1200.5");
        assertThat(quote.getAmplitude()).isEqualByComparingTo("-3.2");
        assertThat(quote.getRate()).isEqualByComparingTo("-0.26");
        assertThat(quote.getTodayHigh()).isEqualByComparingTo("1205.8");
        assertThat(quote.getTodayLow()).isEqualByComparingTo("1190.1");
        server.verify();
    }
}
