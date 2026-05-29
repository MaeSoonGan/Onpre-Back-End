package com.maesungan.onprem.event.order;

import java.time.LocalDateTime;

public record OrderModifyEvent(
        Long orderId,
        Long accountId,
        ModifyType modifyType,
        Long newPrice,
        Long newQuantity,
        LocalDateTime requestedAt
) {
}
