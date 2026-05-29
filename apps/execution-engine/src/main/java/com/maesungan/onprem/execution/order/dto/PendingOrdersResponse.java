package com.maesungan.onprem.execution.order.dto;

import com.maesungan.onprem.execution.order.domain.OrderEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "미체결 주문 목록 조회 응답")
public record PendingOrdersResponse(
        @Schema(description = "미체결 주문 건수", example = "2")
        int totalCount,
        @Schema(description = "미체결 주문 목록")
        List<PendingOrderResponse> orders
) {

    public static PendingOrdersResponse from(List<OrderEntity> orders) {
        List<PendingOrderResponse> responses = orders.stream()
                .map(PendingOrderResponse::from)
                .toList();

        return new PendingOrdersResponse(responses.size(), responses);
    }
}
