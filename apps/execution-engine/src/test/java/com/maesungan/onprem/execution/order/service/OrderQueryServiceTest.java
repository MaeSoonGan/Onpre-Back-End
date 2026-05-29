package com.maesungan.onprem.execution.order.service;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderStatus;
import com.maesungan.onprem.execution.order.domain.OrderType;
import com.maesungan.onprem.execution.order.domain.PriceType;
import com.maesungan.onprem.execution.order.dto.OrderStatusResponse;
import com.maesungan.onprem.execution.order.dto.PendingOrdersResponse;
import com.maesungan.onprem.execution.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrderQueryServiceTest {

    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final OrderQueryService orderQueryService = new OrderQueryService(orderRepository);

    @Test
    void getOrderStatusReturnsOrderStatus() {
        OrderEntity order = order();
        when(orderRepository.findById(5001L)).thenReturn(Optional.of(order));

        OrderStatusResponse response = orderQueryService.getOrderStatus(5001L);

        assertThat(response.orderId()).isEqualTo(5001L);
        assertThat(response.accountId()).isEqualTo(1001L);
        assertThat(response.stockCode()).isEqualTo("005930");
        assertThat(response.orderType()).isEqualTo(OrderType.BUY);
        assertThat(response.priceType()).isEqualTo(PriceType.LIMIT);
        assertThat(response.remainQuantity()).isEqualTo(5L);
        assertThat(response.status()).isEqualTo(OrderStatus.PARTIAL_FILLED);
    }

    @Test
    void getOrderStatusThrowsWhenOrderDoesNotExist() {
        when(orderRepository.findById(5001L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderQueryService.getOrderStatus(5001L))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ORDER_NOT_FOUND));
    }

    @Test
    void getPendingOrdersReturnsPendingOrderList() {
        when(orderRepository.findPendingOrdersByAccountId(1001L)).thenReturn(List.of(order()));

        PendingOrdersResponse response = orderQueryService.getPendingOrders(1001L);

        assertThat(response.totalCount()).isEqualTo(1);
        assertThat(response.orders()).hasSize(1);
        assertThat(response.orders().get(0).orderId()).isEqualTo(5001L);
        assertThat(response.orders().get(0).remainQuantity()).isEqualTo(5L);
    }

    private OrderEntity order() {
        return new OrderEntity(
                5001L,
                1001L,
                "005930",
                "삼성전자",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                10L,
                5L,
                5L,
                OrderStatus.PARTIAL_FILLED,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30),
                LocalDateTime.of(2026, 5, 28, 10, 16, 2)
        );
    }
}
