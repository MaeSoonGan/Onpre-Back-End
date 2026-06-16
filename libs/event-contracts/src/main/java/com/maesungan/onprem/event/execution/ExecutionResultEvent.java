package com.maesungan.onprem.event.execution;

import com.maesungan.onprem.event.order.OrderStatus;
import com.maesungan.onprem.event.order.OrderType;

import java.time.LocalDateTime;

public record ExecutionResultEvent(
        Long executionId,
        Long orderId,
        Long accountId,
        String stockCode,
        String stockName,
        OrderType orderType,
        Long executedPrice,
        Long executedQuantity,
        Long executedAmount,
        Long remainQuantity,
        OrderStatus orderStatus,
        LocalDateTime executedAt
) {
}
