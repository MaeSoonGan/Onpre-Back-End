package com.maesungan.onprem.execution.order.service;

import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderStatus;
import com.maesungan.onprem.execution.order.domain.OrderType;
import com.maesungan.onprem.execution.order.domain.PriceType;
import com.maesungan.onprem.execution.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderAutoCancelServiceTest {

    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final OrderAutoCancelService orderAutoCancelService = new OrderAutoCancelService(orderRepository);

    @Test
    void cancelPendingOrdersCancelsAllPendingOrders() {
        OrderEntity acceptedOrder = order(5001L, 0L, 10L, OrderStatus.ACCEPTED);
        OrderEntity partiallyFilledOrder = order(5002L, 5L, 5L, OrderStatus.PARTIALLY_FILLED);
        LocalDateTime canceledAt = LocalDateTime.of(2026, 5, 28, 15, 30);
        when(orderRepository.findPendingOrdersForUpdate())
                .thenReturn(List.of(acceptedOrder, partiallyFilledOrder));

        int canceledCount = orderAutoCancelService.cancelPendingOrders(canceledAt);

        assertThat(canceledCount).isEqualTo(2);
        assertThat(acceptedOrder.getStatus()).isEqualTo(OrderStatus.CANCELED);
        assertThat(acceptedOrder.getCanceledQuantity()).isEqualTo(10L);
        assertThat(acceptedOrder.getRemainingQuantity()).isZero();
        assertThat(acceptedOrder.getCanceledAt()).isEqualTo(canceledAt);
        assertThat(partiallyFilledOrder.getStatus()).isEqualTo(OrderStatus.PARTIALLY_CANCELED);
        assertThat(partiallyFilledOrder.getCanceledQuantity()).isEqualTo(5L);
        assertThat(partiallyFilledOrder.getRemainingQuantity()).isZero();
        verify(orderRepository).saveAll(List.of(acceptedOrder, partiallyFilledOrder));
    }

    @Test
    void cancelPendingOrdersReturnsZeroWhenNoPendingOrdersExist() {
        when(orderRepository.findPendingOrdersForUpdate()).thenReturn(List.of());

        int canceledCount = orderAutoCancelService.cancelPendingOrders(
                LocalDateTime.of(2026, 5, 28, 15, 30)
        );

        assertThat(canceledCount).isZero();
        verify(orderRepository).saveAll(List.of());
    }

    private OrderEntity order(Long orderId, Long executedQuantity, Long remainingQuantity, OrderStatus status) {
        return new OrderEntity(
                orderId,
                null,
                1001L,
                3001L,
                4001L,
                9001L,
                "005930",
                "Samsung Electronics",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                10L,
                executedQuantity,
                0L,
                remainingQuantity,
                status,
                null,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30),
                LocalDateTime.of(2026, 5, 28, 10, 15, 30),
                null,
                null,
                LocalDateTime.of(2026, 5, 28, 10, 16, 2)
        );
    }
}
