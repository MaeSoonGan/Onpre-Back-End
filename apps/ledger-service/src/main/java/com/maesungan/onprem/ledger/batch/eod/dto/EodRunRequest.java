package com.maesungan.onprem.ledger.batch.eod.dto;

import java.time.LocalDate;

public record EodRunRequest(
        LocalDate targetDate
) {
}
