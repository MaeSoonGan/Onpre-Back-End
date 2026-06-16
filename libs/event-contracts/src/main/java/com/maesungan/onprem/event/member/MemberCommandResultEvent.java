package com.maesungan.onprem.event.member;

import java.time.LocalDateTime;
import java.util.Map;

public record MemberCommandResultEvent(
        MemberCommandResultType eventType,
        String requestId,
        Long memberId,
        MemberCommandResultStatus status,
        String reason,
        Map<String, Object> payload,
        LocalDateTime occurredAt
) {
}
