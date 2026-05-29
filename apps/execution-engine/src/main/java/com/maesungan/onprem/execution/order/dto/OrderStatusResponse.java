package com.maesungan.onprem.execution.order.dto;

import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderStatus;
import com.maesungan.onprem.execution.order.domain.OrderType;
import com.maesungan.onprem.execution.order.domain.PriceType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "주문 상태 조회 응답")
public record OrderStatusResponse(
        @Schema(description = "주문 ID", example = "5001")
        Long orderId,
        @Schema(description = "계좌 ID", example = "1001")
        Long accountId,
        @Schema(description = "종목코드", example = "005930")
        String stockCode,
        @Schema(description = "종목명", example = "삼성전자")
        String stockName,
        @Schema(description = "주문 유형", example = "BUY", allowableValues = {"BUY", "SELL"})
        OrderType orderType,
        @Schema(description = "가격 유형", example = "LIMIT", allowableValues = {"MARKET", "LIMIT"})
        PriceType priceType,
        @Schema(description = "주문 가격. 시장가 주문은 null일 수 있습니다.", example = "72000")
        Long orderPrice,
        @Schema(description = "주문 수량", example = "10")
        Long orderQuantity,
        @Schema(description = "누적 체결 수량", example = "5")
        Long executedQuantity,
        @Schema(description = "미체결 잔량", example = "5")
        Long remainQuantity,
        @Schema(description = "주문 상태", example = "PARTIAL_FILLED", allowableValues = {"ACCEPTED", "FILLED", "PARTIAL_FILLED", "CANCELED", "REJECTED"})
        OrderStatus status,
        @Schema(description = "주문 시각", example = "2026-05-28T10:15:30")
        LocalDateTime createdAt,
        @Schema(description = "최종 수정 시각", example = "2026-05-28T10:16:02")
        LocalDateTime updatedAt
) {

    public static OrderStatusResponse from(OrderEntity order) {
        return new OrderStatusResponse(
                order.getOrderId(),
                order.getAccountId(),
                order.getStockCode(),
                order.getStockName(),
                order.getOrderType(),
                order.getPriceType(),
                order.getOrderPrice(),
                order.getOrderQuantity(),
                order.getExecutedQuantity(),
                order.getRemainingQuantity(),
                order.getStatus(),
                order.getOrderedAt(),
                order.getUpdatedAt()
        );
    }
}
