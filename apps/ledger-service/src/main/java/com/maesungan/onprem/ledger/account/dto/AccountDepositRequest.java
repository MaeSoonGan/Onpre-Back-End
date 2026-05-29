package com.maesungan.onprem.ledger.account.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AccountDepositRequest(
        @NotNull(message = "입금 금액은 필수입니다.")
        @Positive(message = "입금 금액은 0보다 커야 합니다.")
        Long amount,

        @Size(max = 500, message = "입금 사유는 500자를 초과할 수 없습니다.")
        String description
) {
}
