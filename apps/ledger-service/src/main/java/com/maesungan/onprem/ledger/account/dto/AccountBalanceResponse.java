package com.maesungan.onprem.ledger.account.dto;

import java.time.LocalDateTime;

public record AccountBalanceResponse(
        Long accountId,
        Long deposit,
        Long marginUsed,
        Long availableBalance,
        Long totalEvaluation,
        Long totalAsset,
        LocalDateTime updatedAt
) {
}
