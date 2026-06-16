package com.maesungan.onprem.member.signup.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MemberPasswordResetRequest(
        @NotBlank
        @Size(max = 100)
        String requestId,

        @NotBlank
        @Email
        @Size(max = 100)
        String email,

        @NotBlank
        String newPassword
) {
}
