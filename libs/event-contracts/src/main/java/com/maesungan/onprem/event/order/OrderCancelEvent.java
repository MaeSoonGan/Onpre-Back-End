package com.maesungan.onprem.event.order;

import java.time.LocalDateTime;

public record OrderCancelEvent(
        Long orderId,
        Long accountId,
        LocalDateTime requestedAt
) {
}
