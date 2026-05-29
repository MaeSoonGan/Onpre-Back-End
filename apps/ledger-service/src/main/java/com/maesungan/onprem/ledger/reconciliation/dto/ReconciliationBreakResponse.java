package com.maesungan.onprem.ledger.reconciliation.dto;

import com.maesungan.onprem.ledger.reconciliation.entity.ReconciliationBreakStatus;
import com.maesungan.onprem.ledger.reconciliation.entity.ReconciliationBreakType;
import java.time.LocalDateTime;

public record ReconciliationBreakResponse(
        Long breakId,
        ReconciliationBreakType type,
        String description,
        String expectedValue,
        String actualValue,
        ReconciliationBreakStatus status,
        LocalDateTime detectedAt,
        LocalDateTime resolvedAt
) {
}
