package com.maesungan.onprem.ledger.holding.dto;

public record HoldingSummaryResponse(
        String stockCode,
        String stockName,
        Long quantity,
        Long averagePurchasePrice,
        Long totalPurchaseAmount
) {
}
