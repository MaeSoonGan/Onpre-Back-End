package com.maesungan.onprem.ledger.account.dto;

import java.time.LocalDateTime;

public record AccountDepositResponse(
        Long accountId,
        Long depositedAmount,
        Long balanceAfter,
        Long transactionId,
        LocalDateTime processedAt
) {
}
