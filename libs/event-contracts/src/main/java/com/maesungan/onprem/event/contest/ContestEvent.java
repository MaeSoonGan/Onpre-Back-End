package com.maesungan.onprem.event.contest;

import java.time.LocalDateTime;

public record ContestEvent(
        ContestEventType eventType,
        Long contestId,
        String title,
        String status,
        Long initialCash,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
