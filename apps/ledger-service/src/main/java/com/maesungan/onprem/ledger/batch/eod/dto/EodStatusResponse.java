package com.maesungan.onprem.ledger.batch.eod.dto;

import com.maesungan.onprem.ledger.batch.eod.entity.EodBatchStatus;
import com.maesungan.onprem.ledger.batch.eod.entity.ReconciliationResult;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record EodStatusResponse(
        Long batchId,
        LocalDate targetDate,
        EodBatchStatus status,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        Long snapshotCount,
        ReconciliationResult reconciliationResult,
        String errorMessage
) {
}
