package com.maesungan.onprem.ledger.holding.dto;

import java.util.List;

public record HoldingDetailResponse(
        Long accountId,
        String stockCode,
        String stockName,
        Long quantity,
        Long averagePurchasePrice,
        Long totalPurchaseAmount,
        Long realizedPnl,
        List<PurchaseHistoryResponse> purchaseHistory
) {
}
