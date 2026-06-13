package com.maesungan.onprem.member.signup.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.util.StringUtils;

public record MemberLoginVerifyRequest(
        @NotBlank
        @Size(max = 100)
        String requestId,

        @Size(max = 50)
        String loginId,

        @Email
        @Size(max = 100)
        String email,

        @NotBlank
        String password
) {

    @AssertTrue
    public boolean isIdentifierPresent() {
        return StringUtils.hasText(loginId) || StringUtils.hasText(email);
    }
}
