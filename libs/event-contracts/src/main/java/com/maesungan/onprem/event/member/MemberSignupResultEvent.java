package com.maesungan.onprem.event.member;

import java.time.LocalDateTime;

public record MemberSignupResultEvent(
        String requestId,
        Long memberId,
        String email,
        String loginId,
        MemberSignupResultStatus status,
        String reason,
        LocalDateTime occurredAt
) {
}
