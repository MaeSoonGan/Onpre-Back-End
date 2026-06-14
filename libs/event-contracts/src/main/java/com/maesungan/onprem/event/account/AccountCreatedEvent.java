package com.maesungan.onprem.event.account;

import java.time.LocalDateTime;

public record AccountCreatedEvent(
        AccountEventType eventType,
        String requestId,
        AccountEventStatus status,
        Long memberId,
        String userId,
        Long contestId,
        Long accountId,
        Long initialCash,
        Long availableCash,
        LocalDateTime createdAt
) {
}
