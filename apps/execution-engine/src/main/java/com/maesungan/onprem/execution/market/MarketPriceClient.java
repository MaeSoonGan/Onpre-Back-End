package com.maesungan.onprem.execution.market;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public interface MarketPriceClient {

    Optional<MarketPrice> getCurrentPrice(String stockCode);

    default Map<String, MarketPrice> getCurrentPrices(Collection<String> stockCodes) {
        return stockCodes.stream()
                .distinct()
                .map(this::getCurrentPrice)
                .flatMap(Optional::stream)
                .collect(Collectors.toMap(MarketPrice::stockCode, Function.identity()));
    }
}
