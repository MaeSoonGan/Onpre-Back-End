package com.maesungan.onprem.member.signup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MemberPasswordChangeRequest(
        @NotBlank
        @Size(max = 100)
        String requestId,

        @NotNull
        Long memberId,

        @NotBlank
        String currentPassword,

        @NotBlank
        String newPassword
) {
}
