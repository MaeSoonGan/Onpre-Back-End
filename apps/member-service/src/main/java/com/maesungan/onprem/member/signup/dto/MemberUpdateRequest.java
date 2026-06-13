package com.maesungan.onprem.member.signup.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.util.StringUtils;

public record MemberUpdateRequest(
        @NotBlank
        @Size(max = 100)
        String requestId,

        @NotNull
        Long memberId,

        @Size(max = 50)
        String nickname,

        @Pattern(regexp = "^[0-9+\\-]{9,20}$")
        String phone
) {

    @AssertTrue
    public boolean isUpdateFieldPresent() {
        return StringUtils.hasText(nickname) || StringUtils.hasText(phone);
    }
}
