package com.maesungan.onprem.member.signup.dto;

import com.maesungan.onprem.event.member.MemberSignupResultStatus;
import java.time.LocalDateTime;

public record MemberSignupResponse(
        String requestId,
        Long memberId,
        String email,
        String loginId,
        MemberSignupResultStatus status,
        String reason,
        LocalDateTime processedAt
) {
}
