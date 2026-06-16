package com.maesungan.onprem.ledger.batch.eod.dto;

import com.maesungan.onprem.ledger.batch.eod.entity.EodBatchStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record EodRunResponse(
        Long batchId,
        LocalDate targetDate,
        EodBatchStatus status,
        LocalDateTime startedAt
) {
}
