package com.maesungan.onprem.ledger.transaction.dto;

import java.time.LocalDateTime;

public record AccountTransactionResponse(
        Long transactionId,
        String type,
        String stockCode,
        String stockName,
        Long price,
        Long quantity,
        Long amount,
        Long balanceAfter,
        LocalDateTime processedAt
) {
}
