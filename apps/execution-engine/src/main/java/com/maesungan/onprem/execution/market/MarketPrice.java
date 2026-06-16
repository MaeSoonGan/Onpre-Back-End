package com.maesungan.onprem.execution.market;

public record MarketPrice(
        String stockCode,
        Long currentPrice
) {

    public MarketPrice {
        if (stockCode == null || stockCode.isBlank()) {
            throw new IllegalArgumentException("stockCode is required.");
        }
        if (currentPrice == null || currentPrice <= 0) {
            throw new IllegalArgumentException("currentPrice must be positive.");
        }
    }
}
