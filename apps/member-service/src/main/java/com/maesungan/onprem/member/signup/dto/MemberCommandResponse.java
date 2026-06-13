package com.maesungan.onprem.member.signup.dto;

import com.maesungan.onprem.event.member.MemberCommandResultStatus;
import com.maesungan.onprem.member.signup.entity.MemberCommandType;
import java.time.LocalDateTime;

public record MemberCommandResponse(
        String requestId,
        MemberCommandType commandType,
        MemberCommandResultStatus status,
        String reason,
        LocalDateTime processedAt
) {
}
