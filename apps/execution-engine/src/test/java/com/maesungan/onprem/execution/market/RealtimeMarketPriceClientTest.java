package com.maesungan.onprem.execution.market;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RealtimeMarketPriceClientTest {

    private final RestTemplate restTemplate = new RestTemplate();
    private final MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
    private final RealtimeMarketPriceClient client = new RealtimeMarketPriceClient(
            restTemplate,
            "http://market-realtime-service/"
    );

    @Test
    void getCurrentPriceReturnsCurrentPrice() {
        server.expect(requestTo("http://market-realtime-service/api/market/price/005930"))
                .andRespond(withSuccess("""
                        {
                          "stockCode": "005930",
                          "stockName": "Samsung Electronics",
                          "currentPrice": 75400,
                          "changePrice": 1200,
                          "changeRate": 1.62,
                          "changeSign": "+",
                          "volume": 12300000,
                          "tradingValue": 927420000000,
                          "high": 75900,
                          "low": 74100,
                          "open": 74200,
                          "timestamp": "2026-05-29T10:15:30"
                        }
                        """, MediaType.APPLICATION_JSON));

        Optional<MarketPrice> result = client.getCurrentPrice("005930");

        assertThat(result).contains(new MarketPrice("005930", 75400L));
        server.verify();
    }

    @Test
    void getCurrentPriceReturnsEmptyWhenRealtimeServiceReturnsNotFound() {
        server.expect(requestTo("http://market-realtime-service/api/market/price/035720"))
                .andRespond(withResourceNotFound()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {
                                  "success": false,
                                  "code": "STOCK_NOT_FOUND",
                                  "message": "Current price does not exist.",
                                  "timestamp": "2026-05-29T10:15:30"
                                }
                                """));

        Optional<MarketPrice> result = client.getCurrentPrice("035720");

        assertThat(result).isEmpty();
        server.verify();
    }

    @Test
    void getCurrentPriceReturnsEmptyWhenRealtimeServiceFails() {
        server.expect(requestTo("http://market-realtime-service/api/market/price/005930"))
                .andRespond(withServerError());

        Optional<MarketPrice> result = client.getCurrentPrice("005930");

        assertThat(result).isEmpty();
        server.verify();
    }

    @Test
    void getCurrentPricesReturnsOnlyFoundPrices() {
        server.expect(requestTo("http://market-realtime-service/api/market/prices?codes=005930,000660,035720"))
                .andRespond(withSuccess("""
                        {
                          "prices": [
                            {
                              "stockCode": "005930",
                              "stockName": "Samsung Electronics",
                              "currentPrice": 75400,
                              "changePrice": 1200,
                              "changeRate": 1.62,
                              "changeSign": "+",
                              "volume": 12300000,
                              "timestamp": "2026-05-29T10:15:30"
                            },
                            {
                              "stockCode": "000660",
                              "stockName": "SK hynix",
                              "currentPrice": 190000,
                              "changePrice": 1000,
                              "changeRate": 0.53,
                              "changeSign": "+",
                              "volume": 5000000,
                              "timestamp": "2026-05-29T10:15:31"
                            }
                          ],
                          "notFound": ["035720"]
                        }
                        """, MediaType.APPLICATION_JSON));

        Map<String, MarketPrice> result = client.getCurrentPrices(
                java.util.List.of("005930", "000660", "035720")
        );

        assertThat(result).containsExactlyInAnyOrderEntriesOf(Map.of(
                "005930", new MarketPrice("005930", 75400L),
                "000660", new MarketPrice("000660", 190000L)
        ));
        server.verify();
    }

    @Test
    void getCurrentPricesReturnsEmptyMapForEmptyInput() {
        Map<String, MarketPrice> result = client.getCurrentPrices(java.util.List.of());

        assertThat(result).isEmpty();
        server.verify();
    }
}
