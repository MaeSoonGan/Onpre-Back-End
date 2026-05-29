package com.maesungan.onprem.execution.market;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@ConditionalOnProperty(
        prefix = "execution.market.realtime",
        name = "enabled",
        havingValue = "false",
        matchIfMissing = true
)
public class UnavailableMarketPriceClient implements MarketPriceClient {

    @Override
    public Optional<MarketPrice> getCurrentPrice(String stockCode) {
        return Optional.empty();
    }
}
