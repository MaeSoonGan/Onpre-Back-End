package com.maesungan.onprem.ledger.holding.dto;

import java.time.LocalDateTime;

public record PurchaseHistoryResponse(
        Long transactionId,
        Long executedPrice,
        Long executedQuantity,
        LocalDateTime executedAt
) {
}
