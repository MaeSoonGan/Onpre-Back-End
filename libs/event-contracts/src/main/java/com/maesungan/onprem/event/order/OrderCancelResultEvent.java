package com.maesungan.onprem.event.order;

import java.time.LocalDateTime;

public record OrderCancelResultEvent(
        OrderCancelResultType eventType,
        String eventId,
        Long orderId,
        Long accountId,
        String stockCode,
        String stockName,
        OrderType side,
        PriceType orderType,
        Long orderPrice,
        Long orderQuantity,
        Long remainingQuantity,
        Long canceledQuantity,
        Long releasedAmount,
        Long updatedDeposit,
        Long updatedAvailableBalance,
        OrderCancelResultStatus status,
        String reason,
        LocalDateTime confirmedAt
) {
}
