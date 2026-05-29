package com.maesungan.onprem.ledger.reconciliation.dto;

import java.time.LocalDate;
import java.util.List;

public record ReconciliationResponse(
        LocalDate targetDate,
        long totalBreakCount,
        long unresolvedCount,
        long resolvedCount,
        List<ReconciliationBreakResponse> breaks
) {
}
