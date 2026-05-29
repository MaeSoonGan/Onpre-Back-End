package com.maesungan.onprem.execution.execution.dto;

import com.maesungan.onprem.execution.execution.domain.ExecutionEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "체결 내역 조회 응답")
public record ExecutionHistoryResponse(
        @Schema(description = "주문 ID", example = "5001")
        Long orderId,
        @Schema(description = "총 체결 수량", example = "10")
        Long totalExecutedQuantity,
        @Schema(description = "총 체결 금액", example = "719500")
        Long totalExecutedAmount,
        @Schema(description = "평균 체결가", example = "71950")
        Long averagePrice,
        @Schema(description = "체결 내역 목록")
        List<ExecutionItemResponse> executions
) {

    public static ExecutionHistoryResponse from(Long orderId, List<ExecutionEntity> executions) {
        long totalExecutedQuantity = executions.stream()
                .mapToLong(ExecutionEntity::getExecutedQuantity)
                .sum();
        long totalExecutedAmount = executions.stream()
                .mapToLong(ExecutionEntity::getExecutedAmount)
                .sum();
        long averagePrice = totalExecutedQuantity == 0 ? 0 : totalExecutedAmount / totalExecutedQuantity;
        List<ExecutionItemResponse> responses = executions.stream()
                .map(ExecutionItemResponse::from)
                .toList();

        return new ExecutionHistoryResponse(
                orderId,
                totalExecutedQuantity,
                totalExecutedAmount,
                averagePrice,
                responses
        );
    }
}
