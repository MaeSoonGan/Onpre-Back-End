package com.maesungan.onprem.event.order;

import java.time.LocalDateTime;

public record OrderRequestEvent(
        Long orderId,
        Long accountId,
        String stockCode,
        String stockName,
        OrderType orderType,
        PriceType priceType,
        Long orderPrice,
        Long orderQuantity,
        LocalDateTime requestedAt
) {
}
