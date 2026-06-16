package com.maesungan.onprem.execution.order.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderEntityTest {

    @Test
    void executeFullyFillsOrder() {
        OrderEntity order = acceptedOrder(10L);
        LocalDateTime executedAt = LocalDateTime.of(2026, 5, 28, 10, 16, 2);

        order.execute(10L, executedAt);

        assertThat(order.getExecutedQuantity()).isEqualTo(10L);
        assertThat(order.getRemainingQuantity()).isZero();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.FILLED);
        assertThat(order.getUpdatedAt()).isEqualTo(executedAt);
    }

    @Test
    void executePartiallyFillsOrderUsingDbNativeStatus() {
        OrderEntity order = acceptedOrder(10L);
        LocalDateTime executedAt = LocalDateTime.of(2026, 5, 28, 10, 16, 2);

        order.execute(6L, executedAt);

        assertThat(order.getExecutedQuantity()).isEqualTo(6L);
        assertThat(order.getRemainingQuantity()).isEqualTo(4L);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PARTIALLY_FILLED);
        assertThat(order.getStatus().getApiValue()).isEqualTo("PARTIAL_FILLED");
    }

    @Test
    void executeRejectsQuantityGreaterThanRemainingQuantity() {
        OrderEntity order = acceptedOrder(10L);

        assertThatThrownBy(() -> order.execute(11L, LocalDateTime.of(2026, 5, 28, 10, 16, 2)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("remainingQuantity");
    }

    @Test
    void rejectClosesUnexecutedOrder() {
        OrderEntity order = acceptedOrder(10L);
        LocalDateTime rejectedAt = LocalDateTime.of(2026, 5, 28, 10, 16, 2);

        order.reject("current price is unavailable.", rejectedAt);

        assertThat(order.getRemainingQuantity()).isZero();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(order.getRejectReason()).isEqualTo("current price is unavailable.");
        assertThat(order.getUpdatedAt()).isEqualTo(rejectedAt);
    }

    @Test
    void rejectDoesNotCloseAlreadyExecutedOrder() {
        OrderEntity order = acceptedOrder(10L);
        order.execute(1L, LocalDateTime.of(2026, 5, 28, 10, 16, 2));

        assertThatThrownBy(() -> order.reject("late reject.", LocalDateTime.of(2026, 5, 28, 10, 16, 3)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("executed order");
    }

    private OrderEntity acceptedOrder(Long quantity) {
        return OrderEntity.accept(
                5001L,
                1001L,
                3001L,
                4001L,
                9001L,
                "005930",
                "Samsung Electronics",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                quantity,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30)
        );
    }
}
