package com.maesungan.onprem.ledger.account.dto;

import java.time.LocalDateTime;

public record AccountResponse(
        Long accountId,
        Long memberId,
        Long contestId,
        String accountType,
        String status,
        Long initialCash,
        LocalDateTime createdAt
) {
}
