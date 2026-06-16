package com.maesungan.onprem.event.contest.participation;

import java.time.LocalDateTime;

public record ContestParticipationEvent(
        ContestParticipationEventType eventType,
        String requestId,
        ContestParticipationStatus status,
        Long memberId,
        String userId,
        Long contestId,
        LocalDateTime confirmedAt
) {
}
