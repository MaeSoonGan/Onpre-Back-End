package com.maesungan.onprem.member.signup.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MemberSignupRequest(
        @NotBlank
        @Size(max = 100)
        String requestId,

        @NotBlank
        @Email
        @Size(max = 100)
        String email,

        @NotBlank
        @Size(min = 4, max = 50)
        String loginId,

        @NotBlank
        @Size(min = 8, max = 100)
        String password,

        @NotBlank
        @Size(max = 50)
        String nickname,

        @NotBlank
        @Pattern(regexp = "^[0-9+\\-]{9,20}$")
        String phone
) {
}
