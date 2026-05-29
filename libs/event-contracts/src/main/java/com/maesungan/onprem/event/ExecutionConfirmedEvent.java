package com.maesungan.onprem.event;

import java.time.LocalDateTime;

public record ExecutionConfirmedEvent(
        Long executionId,
        Long orderId,
        Long accountId,
        String stockCode,
        String stockName,
        String orderType,
        Long executedPrice,
        Long executedQuantity,
        Long executedAmount,
        Long updatedDeposit,
        Long updatedAvailableBalance,
        Long holdingQuantity,
        Long holdingAveragePrice,
        LocalDateTime confirmedAt
) {
}
