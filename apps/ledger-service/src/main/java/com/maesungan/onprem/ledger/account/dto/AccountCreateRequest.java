package com.maesungan.onprem.ledger.account.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AccountCreateRequest(
        @NotNull
        Long memberId,

        String userId,

        @NotNull
        @Min(0)
        Long contestId
) {
}
