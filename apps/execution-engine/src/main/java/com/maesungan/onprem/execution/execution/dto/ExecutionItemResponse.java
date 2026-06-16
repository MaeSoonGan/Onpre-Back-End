package com.maesungan.onprem.execution.execution.dto;

import com.maesungan.onprem.execution.execution.domain.ExecutionEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "체결 내역 항목")
public record ExecutionItemResponse(
        @Schema(description = "체결 ID", example = "8001")
        Long executionId,
        @Schema(description = "체결 가격", example = "72000")
        Long executedPrice,
        @Schema(description = "체결 수량", example = "6")
        Long executedQuantity,
        @Schema(description = "체결 금액", example = "432000")
        Long executedAmount,
        @Schema(description = "체결 시각", example = "2026-05-28T10:16:02")
        LocalDateTime executedAt
) {

    public static ExecutionItemResponse from(ExecutionEntity execution) {
        return new ExecutionItemResponse(
                execution.getExecutionId(),
                execution.getExecutedPrice(),
                execution.getExecutedQuantity(),
                execution.getExecutedAmount(),
                execution.getExecutedAt()
        );
    }
}
