package com.maesungan.onprem.execution.execution.service;

import com.maesungan.onprem.event.execution.ExecutionResultEvent;
import com.maesungan.onprem.execution.execution.domain.ExecutionEntity;
import com.maesungan.onprem.execution.execution.messaging.ExecutionResultPublisher;
import com.maesungan.onprem.execution.execution.repository.ExecutionRepository;
import com.maesungan.onprem.execution.market.MarketPrice;
import com.maesungan.onprem.execution.market.MarketPriceClient;
import com.maesungan.onprem.execution.market.MarketTimeService;
import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderStatus;
import com.maesungan.onprem.execution.order.domain.OrderType;
import com.maesungan.onprem.execution.order.domain.PriceType;
import com.maesungan.onprem.execution.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OrderExecutionServiceTest {

    private final MarketPriceClient marketPriceClient = mock(MarketPriceClient.class);
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final ExecutionRepository executionRepository = mock(ExecutionRepository.class);
    private final ExecutionResultPublisher executionResultPublisher = mock(ExecutionResultPublisher.class);
    private final MarketTimeService marketTimeService = mock(MarketTimeService.class);
    private final OrderExecutionService orderExecutionService = new OrderExecutionService(
            marketPriceClient,
            orderRepository,
            executionRepository,
            executionResultPublisher,
            marketTimeService
    );

    @Test
    void matchLimitOrdersExecutesBuyAndSellOrdersAtCurrentPrice() {
        OrderEntity buyOrder = limitOrder(5001L, OrderType.BUY, 73000L, 10L);
        OrderEntity sellOrder = limitOrder(5002L, OrderType.SELL, 71000L, 5L);
        LocalDateTime matchedAt = LocalDateTime.of(2026, 5, 28, 10, 16, 2);
        when(marketTimeService.isTradingOpenAt(matchedAt)).thenReturn(true);
        when(orderRepository.findPendingLimitStockCodes()).thenReturn(List.of("005930"));
        when(marketPriceClient.getCurrentPrices(List.of("005930")))
                .thenReturn(Map.of("005930", new MarketPrice("005930", 72000L)));
        when(orderRepository.findExecutableBuyLimitOrdersForUpdate("005930", 72000L))
                .thenReturn(List.of(buyOrder));
        when(orderRepository.findExecutableSellLimitOrdersForUpdate("005930", 72000L))
                .thenReturn(List.of(sellOrder));
        long[] executionIds = {8000L};
        when(executionRepository.saveAndFlush(any(ExecutionEntity.class)))
                .thenAnswer(invocation -> withExecutionId(invocation.getArgument(0), ++executionIds[0]));

        int executionCount = orderExecutionService.matchLimitOrders(matchedAt);

        assertThat(executionCount).isEqualTo(2);
        assertThat(buyOrder.getExecutedQuantity()).isEqualTo(10L);
        assertThat(buyOrder.getRemainingQuantity()).isZero();
        assertThat(buyOrder.getStatus()).isEqualTo(OrderStatus.FILLED);
        assertThat(sellOrder.getExecutedQuantity()).isEqualTo(5L);
        assertThat(sellOrder.getRemainingQuantity()).isZero();
        assertThat(sellOrder.getStatus()).isEqualTo(OrderStatus.FILLED);

        ArgumentCaptor<ExecutionEntity> executionCaptor = ArgumentCaptor.forClass(ExecutionEntity.class);
        verify(executionRepository, times(2)).saveAndFlush(executionCaptor.capture());
        assertThat(executionCaptor.getAllValues())
                .extracting(ExecutionEntity::getOrderId)
                .containsExactly(5001L, 5002L);
        assertThat(executionCaptor.getAllValues())
                .extracting(ExecutionEntity::getExecutedPrice)
                .containsExactly(72000L, 72000L);
        assertThat(executionCaptor.getAllValues())
                .extracting(ExecutionEntity::getExecutedAmount)
                .containsExactly(720000L, 360000L);
        verify(orderRepository).save(buyOrder);
        verify(orderRepository).save(sellOrder);

        ArgumentCaptor<ExecutionResultEvent> eventCaptor = ArgumentCaptor.forClass(ExecutionResultEvent.class);
        verify(executionResultPublisher, times(2)).publish(eventCaptor.capture());
        assertThat(eventCaptor.getAllValues())
                .extracting(ExecutionResultEvent::executionId)
                .containsExactly(8001L, 8002L);
        assertThat(eventCaptor.getAllValues())
                .extracting(ExecutionResultEvent::orderId)
                .containsExactly(5001L, 5002L);
        assertThat(eventCaptor.getAllValues())
                .extracting(ExecutionResultEvent::orderStatus)
                .containsExactly(
                        com.maesungan.onprem.event.order.OrderStatus.FILLED,
                        com.maesungan.onprem.event.order.OrderStatus.FILLED
                );
    }

    @Test
    void matchLimitOrdersSkipsStockWithoutCurrentPrice() {
        LocalDateTime matchedAt = LocalDateTime.of(2026, 5, 28, 10, 16, 2);
        when(marketTimeService.isTradingOpenAt(matchedAt)).thenReturn(true);
        when(orderRepository.findPendingLimitStockCodes()).thenReturn(List.of("005930"));
        when(marketPriceClient.getCurrentPrices(List.of("005930"))).thenReturn(Map.of());

        int executionCount = orderExecutionService.matchLimitOrders(matchedAt);

        assertThat(executionCount).isZero();
        verifyNoInteractions(executionRepository, executionResultPublisher);
    }

    @Test
    void matchLimitOrdersReturnsZeroWhenNoPendingLimitStocksExist() {
        LocalDateTime matchedAt = LocalDateTime.of(2026, 5, 28, 10, 16, 2);
        when(marketTimeService.isTradingOpenAt(matchedAt)).thenReturn(true);
        when(orderRepository.findPendingLimitStockCodes()).thenReturn(List.of());

        int executionCount = orderExecutionService.matchLimitOrders(matchedAt);

        assertThat(executionCount).isZero();
        verifyNoInteractions(marketPriceClient, executionRepository, executionResultPublisher);
    }

    @Test
    void matchLimitOrdersSkipsOutsideTradingHours() {
        LocalDateTime matchedAt = LocalDateTime.of(2026, 5, 28, 8, 45, 0);
        when(marketTimeService.isTradingOpenAt(matchedAt)).thenReturn(false);

        int executionCount = orderExecutionService.matchLimitOrders(matchedAt);

        assertThat(executionCount).isZero();
        verifyNoInteractions(orderRepository, marketPriceClient, executionRepository, executionResultPublisher);
    }

    @Test
    void executeMarketOrderFullyFillsOrderAndPublishesExecutionResult() {
        OrderEntity order = marketOrder();
        LocalDateTime executedAt = LocalDateTime.of(2026, 5, 28, 10, 16, 2);
        when(marketTimeService.isTradingOpenAt(executedAt)).thenReturn(true);
        when(marketPriceClient.getCurrentPrice("005930"))
                .thenReturn(Optional.of(new MarketPrice("005930", 72000L)));
        when(executionRepository.saveAndFlush(any(ExecutionEntity.class)))
                .thenAnswer(invocation -> withExecutionId(invocation.getArgument(0), 8001L));

        orderExecutionService.executeMarketOrder(order, executedAt);

        assertThat(order.getExecutedQuantity()).isEqualTo(10L);
        assertThat(order.getRemainingQuantity()).isZero();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.FILLED);

        ArgumentCaptor<ExecutionEntity> executionCaptor = ArgumentCaptor.forClass(ExecutionEntity.class);
        verify(executionRepository).saveAndFlush(executionCaptor.capture());
        ExecutionEntity execution = executionCaptor.getValue();
        assertThat(execution.getExecutionId()).isNull();
        assertThat(execution.getOrderId()).isEqualTo(5001L);
        assertThat(execution.getExecutedPrice()).isEqualTo(72000L);
        assertThat(execution.getExecutedQuantity()).isEqualTo(10L);
        assertThat(execution.getExecutedAmount()).isEqualTo(720000L);
        assertThat(execution.getRemainingQuantityAfter()).isZero();
        assertThat(execution.getOrderStatusAfter()).isEqualTo(OrderStatus.FILLED);
        verify(orderRepository).save(order);

        ArgumentCaptor<ExecutionResultEvent> eventCaptor = ArgumentCaptor.forClass(ExecutionResultEvent.class);
        verify(executionResultPublisher).publish(eventCaptor.capture());
        ExecutionResultEvent event = eventCaptor.getValue();
        assertThat(event.executionId()).isEqualTo(8001L);
        assertThat(event.orderId()).isEqualTo(5001L);
        assertThat(event.accountId()).isEqualTo(1001L);
        assertThat(event.stockCode()).isEqualTo("005930");
        assertThat(event.orderType()).isEqualTo(com.maesungan.onprem.event.order.OrderType.BUY);
        assertThat(event.executedPrice()).isEqualTo(72000L);
        assertThat(event.executedQuantity()).isEqualTo(10L);
        assertThat(event.executedAmount()).isEqualTo(720000L);
        assertThat(event.remainQuantity()).isZero();
        assertThat(event.orderStatus()).isEqualTo(com.maesungan.onprem.event.order.OrderStatus.FILLED);
        assertThat(event.executedAt()).isEqualTo(executedAt);
    }

    @Test
    void executeMarketOrderRejectsOrderWhenCurrentPriceIsUnavailable() {
        OrderEntity order = marketOrder();
        LocalDateTime rejectedAt = LocalDateTime.of(2026, 5, 28, 10, 16, 2);
        when(marketTimeService.isTradingOpenAt(rejectedAt)).thenReturn(true);
        when(marketPriceClient.getCurrentPrice("005930")).thenReturn(Optional.empty());

        orderExecutionService.executeMarketOrder(order, rejectedAt);

        assertThat(order.getExecutedQuantity()).isZero();
        assertThat(order.getRemainingQuantity()).isZero();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(order.getRejectReason()).isEqualTo("Current price is unavailable.");
        assertThat(order.getUpdatedAt()).isEqualTo(rejectedAt);
        verify(orderRepository).save(order);
        verifyNoInteractions(executionRepository, executionResultPublisher);
    }

    @Test
    void executeMarketOrderRejectsOrderOutsideTradingHours() {
        OrderEntity order = marketOrder();
        LocalDateTime rejectedAt = LocalDateTime.of(2026, 5, 28, 8, 45, 0);
        when(marketTimeService.isTradingOpenAt(rejectedAt)).thenReturn(false);

        orderExecutionService.executeMarketOrder(order, rejectedAt);

        assertThat(order.getExecutedQuantity()).isZero();
        assertThat(order.getRemainingQuantity()).isZero();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(order.getRejectReason()).isEqualTo("Market is not open.");
        verify(orderRepository).save(order);
        verifyNoInteractions(marketPriceClient, executionRepository, executionResultPublisher);
    }

    @Test
    void executeMarketOrderRejectsNonMarketOrder() {
        OrderEntity order = OrderEntity.accept(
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
                10L,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30)
        );

        assertThatThrownBy(() -> orderExecutionService.executeMarketOrder(
                order,
                LocalDateTime.of(2026, 5, 28, 10, 16, 2)
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("market orders");

        verifyNoInteractions(marketPriceClient, executionRepository, executionResultPublisher);
        verify(orderRepository, never()).save(any());
    }

    private OrderEntity marketOrder() {
        return OrderEntity.accept(
                5001L,
                1001L,
                3001L,
                4001L,
                9001L,
                "005930",
                "Samsung Electronics",
                OrderType.BUY,
                PriceType.MARKET,
                null,
                10L,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30)
        );
    }

    private OrderEntity limitOrder(Long orderId, OrderType orderType, Long orderPrice, Long quantity) {
        return OrderEntity.accept(
                orderId,
                1001L,
                3001L,
                4001L,
                9001L,
                "005930",
                "Samsung Electronics",
                orderType,
                PriceType.LIMIT,
                orderPrice,
                quantity,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30)
        );
    }

    private ExecutionEntity withExecutionId(ExecutionEntity execution, Long executionId) {
        return new ExecutionEntity(
                executionId,
                execution.getOrderId(),
                execution.getAccountId(),
                execution.getMemberId(),
                execution.getContestId(),
                execution.getStockId(),
                execution.getStockCode(),
                execution.getStockName(),
                execution.getOrderType(),
                execution.getExecutedPrice(),
                execution.getExecutedQuantity(),
                execution.getExecutedAmount(),
                execution.getRemainingQuantityAfter(),
                execution.getOrderStatusAfter(),
                execution.getExecutedAt(),
                execution.getCreatedAt()
        );
    }
}
