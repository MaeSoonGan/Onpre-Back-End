package com.maesungan.onprem.execution.market;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(
        prefix = "execution.market.realtime",
        name = "enabled",
        havingValue = "true"
)
public class RealtimeMarketPriceClient implements MarketPriceClient {

    private static final Logger log = LoggerFactory.getLogger(RealtimeMarketPriceClient.class);

    private final RestTemplate restTemplate;
    private final String baseUrl;

    @Autowired
    public RealtimeMarketPriceClient(
            RestTemplateBuilder restTemplateBuilder,
            @Value("${execution.market.realtime.base-url}") String baseUrl,
            @Value("${execution.market.realtime.connect-timeout:3s}") Duration connectTimeout,
            @Value("${execution.market.realtime.read-timeout:3s}") Duration readTimeout
    ) {
        this(
                restTemplateBuilder
                        .setConnectTimeout(connectTimeout)
                        .setReadTimeout(readTimeout)
                        .build(),
                baseUrl
        );
    }

    RealtimeMarketPriceClient(RestTemplate restTemplate, String baseUrl) {
        if (!StringUtils.hasText(baseUrl)) {
            throw new IllegalArgumentException("execution.market.realtime.base-url is required.");
        }
        this.restTemplate = restTemplate;
        this.baseUrl = trimTrailingSlash(baseUrl);
    }

    @Override
    public Optional<MarketPrice> getCurrentPrice(String stockCode) {
        String url = UriComponentsBuilder.fromHttpUrl(baseUrl)
                .path("/api/market/price/{stockCode}")
                .buildAndExpand(stockCode)
                .toUriString();

        try {
            PriceResponse response = restTemplate.getForObject(url, PriceResponse.class);
            return toMarketPrice(response);
        } catch (HttpClientErrorException.NotFound exception) {
            log.debug("Current price was not found. stockCode={}", stockCode);
            return Optional.empty();
        } catch (RestClientException exception) {
            log.warn("Failed to get current price from realtime service. stockCode={}", stockCode, exception);
            return Optional.empty();
        }
    }

    @Override
    public Map<String, MarketPrice> getCurrentPrices(Collection<String> stockCodes) {
        List<String> distinctStockCodes = stockCodes.stream()
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        if (distinctStockCodes.isEmpty()) {
            return Map.of();
        }

        String url = UriComponentsBuilder.fromHttpUrl(baseUrl)
                .path("/api/market/prices")
                .queryParam("codes", String.join(",", distinctStockCodes))
                .toUriString();

        try {
            ResponseEntity<PricesResponse> response = restTemplate.getForEntity(url, PricesResponse.class);
            PricesResponse body = response.getBody();
            if (body == null || body.prices() == null) {
                return Map.of();
            }

            return body.prices().stream()
                    .map(this::toMarketPrice)
                    .flatMap(Optional::stream)
                    .collect(Collectors.toMap(MarketPrice::stockCode, Function.identity(), (left, right) -> left));
        } catch (RestClientException exception) {
            log.warn("Failed to get current prices from realtime service. stockCodes={}", distinctStockCodes, exception);
            return Map.of();
        }
    }

    private Optional<MarketPrice> toMarketPrice(PriceResponse response) {
        if (response == null || !StringUtils.hasText(response.stockCode()) || response.currentPrice() == null) {
            return Optional.empty();
        }
        return Optional.of(new MarketPrice(response.stockCode(), response.currentPrice()));
    }

    private String trimTrailingSlash(String value) {
        String trimmed = value.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PriceResponse(
            String stockCode,
            String stockName,
            Long currentPrice,
            Long changePrice,
            Double changeRate,
            String changeSign,
            Long volume,
            Long tradingValue,
            Long high,
            Long low,
            Long open,
            String timestamp
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PricesResponse(
            List<PriceResponse> prices,
            List<String> notFound
    ) {
    }
}
