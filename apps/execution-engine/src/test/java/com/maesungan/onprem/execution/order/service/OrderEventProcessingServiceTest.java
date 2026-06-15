package com.maesungan.onprem.execution.order.service;

import com.maesungan.onprem.event.order.ModifyType;
import com.maesungan.onprem.event.order.OrderCancelEvent;
import com.maesungan.onprem.event.order.OrderCancelResultEvent;
import com.maesungan.onprem.event.order.OrderCancelResultStatus;
import com.maesungan.onprem.event.order.OrderCancelResultType;
import com.maesungan.onprem.event.order.OrderModifyEvent;
import com.maesungan.onprem.event.order.OrderRequestEvent;
import com.maesungan.onprem.execution.execution.service.OrderExecutionService;
import com.maesungan.onprem.execution.market.MarketTimeService;
import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderStatus;
import com.maesungan.onprem.execution.order.domain.OrderType;
import com.maesungan.onprem.execution.order.domain.PriceType;
import com.maesungan.onprem.execution.order.messaging.OrderCancelResultPublisher;
import com.maesungan.onprem.execution.order.repository.OrderRepository;
import com.maesungan.onprem.execution.reference.domain.AccountBalanceReferenceEntity;
import com.maesungan.onprem.execution.reference.domain.AccountReferenceEntity;
import com.maesungan.onprem.execution.reference.domain.StockReferenceEntity;
import com.maesungan.onprem.execution.reference.repository.AccountBalanceReferenceRepository;
import com.maesungan.onprem.execution.reference.repository.AccountReferenceRepository;
import com.maesungan.onprem.execution.reference.repository.StockReferenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OrderEventProcessingServiceTest {

    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final AccountReferenceRepository accountReferenceRepository = mock(AccountReferenceRepository.class);
    private final StockReferenceRepository stockReferenceRepository = mock(StockReferenceRepository.class);
    private final OrderExecutionService orderExecutionService = mock(OrderExecutionService.class);
    private final MarketTimeService marketTimeService = mock(MarketTimeService.class);
    private final AccountBalanceReferenceRepository accountBalanceReferenceRepository =
            mock(AccountBalanceReferenceRepository.class);
    private final OrderCancelResultPublisher orderCancelResultPublisher = mock(OrderCancelResultPublisher.class);
    private final OrderEventProcessingService orderEventProcessingService = new OrderEventProcessingService(
            orderRepository,
            accountReferenceRepository,
            stockReferenceRepository,
            orderExecutionService,
            marketTimeService,
            accountBalanceReferenceRepository,
            orderCancelResultPublisher
    );

    @BeforeEach
    void setUp() {
        LocalDateTime processedAt = LocalDateTime.of(2026, 5, 28, 10, 16, 2);
        when(marketTimeService.now()).thenReturn(processedAt);
        when(marketTimeService.isOrderAcceptableAt(processedAt)).thenReturn(true);
    }

    @Test
    void processOrderRequestSavesAcceptedOrder() {
        OrderRequestEvent event = orderRequestEvent();
        when(orderRepository.existsById(5001L)).thenReturn(false);
        when(accountReferenceRepository.findById(1001L))
                .thenReturn(Optional.of(new AccountReferenceEntity(1001L, 3001L, 4001L)));
        when(stockReferenceRepository.findByStockCode("005930"))
                .thenReturn(Optional.of(new StockReferenceEntity(9001L, "005930")));

        orderEventProcessingService.processOrderRequest(event);

        ArgumentCaptor<OrderEntity> captor = ArgumentCaptor.forClass(OrderEntity.class);
        verify(orderRepository).save(captor.capture());

        OrderEntity savedOrder = captor.getValue();
        assertThat(savedOrder.getOrderId()).isEqualTo(5001L);
        assertThat(savedOrder.getAccountId()).isEqualTo(1001L);
        assertThat(savedOrder.getMemberId()).isEqualTo(3001L);
        assertThat(savedOrder.getContestId()).isEqualTo(4001L);
        assertThat(savedOrder.getStockId()).isEqualTo(9001L);
        assertThat(savedOrder.getStockCode()).isEqualTo("005930");
        assertThat(savedOrder.getStockName()).isEqualTo("삼성전자");
        assertThat(savedOrder.getOrderType()).isEqualTo(OrderType.BUY);
        assertThat(savedOrder.getPriceType()).isEqualTo(PriceType.LIMIT);
        assertThat(savedOrder.getOrderPrice()).isEqualTo(72000L);
        assertThat(savedOrder.getOrderQuantity()).isEqualTo(10L);
        assertThat(savedOrder.getExecutedQuantity()).isZero();
        assertThat(savedOrder.getCanceledQuantity()).isZero();
        assertThat(savedOrder.getRemainingQuantity()).isEqualTo(10L);
        assertThat(savedOrder.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
        assertThat(savedOrder.getOrderedAt()).isEqualTo(event.requestedAt());
        assertThat(savedOrder.getAcceptedAt()).isEqualTo(event.requestedAt());
        assertThat(savedOrder.getUpdatedAt()).isEqualTo(event.requestedAt());
        verifyNoInteractions(orderExecutionService);
    }

    @Test
    void processOrderRequestExecutesMarketOrderImmediately() {
        OrderRequestEvent event = new OrderRequestEvent(
                5001L,
                1001L,
                "005930",
                "?쇱꽦?꾩옄",
                com.maesungan.onprem.event.order.OrderType.BUY,
                com.maesungan.onprem.event.order.PriceType.MARKET,
                null,
                10L,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30));
        when(orderRepository.existsById(5001L)).thenReturn(false);
        when(accountReferenceRepository.findById(1001L))
                .thenReturn(Optional.of(new AccountReferenceEntity(1001L, 3001L, 4001L)));
        when(stockReferenceRepository.findByStockCode("005930"))
                .thenReturn(Optional.of(new StockReferenceEntity(9001L, "005930")));

        orderEventProcessingService.processOrderRequest(event);

        ArgumentCaptor<OrderEntity> captor = ArgumentCaptor.forClass(OrderEntity.class);
        verify(orderRepository).save(captor.capture());

        OrderEntity savedOrder = captor.getValue();
        assertThat(savedOrder.getPriceType()).isEqualTo(PriceType.MARKET);
        assertThat(savedOrder.getOrderPrice()).isNull();
        verify(orderExecutionService).executeMarketOrder(savedOrder, LocalDateTime.of(2026, 5, 28, 10, 16, 2));
    }

    @Test
    void processOrderRequestRejectsOrderOutsideOrderAcceptHours() {
        LocalDateTime processedAt = LocalDateTime.of(2026, 5, 28, 16, 0, 0);
        when(marketTimeService.now()).thenReturn(processedAt);
        when(marketTimeService.isOrderAcceptableAt(processedAt)).thenReturn(false);
        OrderRequestEvent event = orderRequestEvent();
        when(orderRepository.existsById(5001L)).thenReturn(false);
        when(accountReferenceRepository.findById(1001L))
                .thenReturn(Optional.of(new AccountReferenceEntity(1001L, 3001L, 4001L)));
        when(stockReferenceRepository.findByStockCode("005930"))
                .thenReturn(Optional.of(new StockReferenceEntity(9001L, "005930")));

        orderEventProcessingService.processOrderRequest(event);

        ArgumentCaptor<OrderEntity> captor = ArgumentCaptor.forClass(OrderEntity.class);
        verify(orderRepository).save(captor.capture());

        OrderEntity savedOrder = captor.getValue();
        assertThat(savedOrder.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(savedOrder.getRemainingQuantity()).isZero();
        assertThat(savedOrder.getRejectReason()).isEqualTo("Market is not accepting orders.");
        assertThat(savedOrder.getUpdatedAt()).isEqualTo(processedAt);
        verifyNoInteractions(orderExecutionService);
    }

    @Test
    void processOrderRequestSkipsAlreadyProcessedOrder() {
        OrderRequestEvent event = orderRequestEvent();
        when(orderRepository.existsById(5001L)).thenReturn(true);

        orderEventProcessingService.processOrderRequest(event);

        verifyNoInteractions(accountReferenceRepository, stockReferenceRepository);
        verifyNoInteractions(orderExecutionService);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void processOrderRequestThrowsWhenAccountDoesNotExist() {
        OrderRequestEvent event = orderRequestEvent();
        when(orderRepository.existsById(5001L)).thenReturn(false);
        when(accountReferenceRepository.findById(1001L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderEventProcessingService.processOrderRequest(event))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Account not found");

        verifyNoInteractions(stockReferenceRepository);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void processOrderRequestThrowsWhenStockDoesNotExist() {
        OrderRequestEvent event = orderRequestEvent();
        when(orderRepository.existsById(5001L)).thenReturn(false);
        when(accountReferenceRepository.findById(1001L))
                .thenReturn(Optional.of(new AccountReferenceEntity(1001L, 3001L, 4001L)));
        when(stockReferenceRepository.findByStockCode("005930")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderEventProcessingService.processOrderRequest(event))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Stock not found");

        verify(orderRepository, never()).save(any());
    }

    @Test
    void processOrderRequestRejectsLimitOrderWithoutPrice() {
        OrderRequestEvent event = new OrderRequestEvent(
                5001L,
                1001L,
                "005930",
                "삼성전자",
                com.maesungan.onprem.event.order.OrderType.BUY,
                com.maesungan.onprem.event.order.PriceType.LIMIT,
                null,
                10L,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30));

        assertThatThrownBy(() -> orderEventProcessingService.processOrderRequest(event))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("orderPrice");

        verifyNoInteractions(accountReferenceRepository, stockReferenceRepository);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void processOrderModifyUpdatesPrice() {
        OrderEntity order = acceptedOrder();
        OrderModifyEvent event = new OrderModifyEvent(
                5001L,
                1001L,
                ModifyType.PRICE,
                71500L,
                null,
                LocalDateTime.of(2026, 5, 28, 10, 20, 0));
        when(orderRepository.findByOrderIdAndAccountIdForUpdate(5001L, 1001L)).thenReturn(Optional.of(order));

        orderEventProcessingService.processOrderModify(event);

        assertThat(order.getOrderPrice()).isEqualTo(71500L);
        assertThat(order.getOrderQuantity()).isEqualTo(10L);
        assertThat(order.getRemainingQuantity()).isEqualTo(10L);
        assertThat(order.getUpdatedAt()).isEqualTo(event.requestedAt());
        verify(orderRepository).save(order);
    }

    @Test
    void processOrderModifyUpdatesQuantity() {
        OrderEntity order = partiallyFilledOrder();
        OrderModifyEvent event = new OrderModifyEvent(
                5001L,
                1001L,
                ModifyType.QUANTITY,
                null,
                8L,
                LocalDateTime.of(2026, 5, 28, 10, 20, 0));
        when(orderRepository.findByOrderIdAndAccountIdForUpdate(5001L, 1001L)).thenReturn(Optional.of(order));

        orderEventProcessingService.processOrderModify(event);

        assertThat(order.getOrderQuantity()).isEqualTo(8L);
        assertThat(order.getExecutedQuantity()).isEqualTo(5L);
        assertThat(order.getRemainingQuantity()).isEqualTo(3L);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PARTIAL_FILLED);
        assertThat(order.getUpdatedAt()).isEqualTo(event.requestedAt());
        verify(orderRepository).save(order);
    }

    @Test
    void processOrderModifyUpdatesPriceAndQuantity() {
        OrderEntity order = acceptedOrder();
        OrderModifyEvent event = new OrderModifyEvent(
                5001L,
                1001L,
                ModifyType.BOTH,
                71500L,
                8L,
                LocalDateTime.of(2026, 5, 28, 10, 20, 0));
        when(orderRepository.findByOrderIdAndAccountIdForUpdate(5001L, 1001L)).thenReturn(Optional.of(order));

        orderEventProcessingService.processOrderModify(event);

        assertThat(order.getOrderPrice()).isEqualTo(71500L);
        assertThat(order.getOrderQuantity()).isEqualTo(8L);
        assertThat(order.getRemainingQuantity()).isEqualTo(8L);
        verify(orderRepository).save(order);
    }

    @Test
    void processOrderModifyRejectsTerminalOrder() {
        OrderEntity order = canceledOrder();
        OrderModifyEvent event = new OrderModifyEvent(
                5001L,
                1001L,
                ModifyType.PRICE,
                71500L,
                null,
                LocalDateTime.of(2026, 5, 28, 10, 20, 0));
        when(orderRepository.findByOrderIdAndAccountIdForUpdate(5001L, 1001L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderEventProcessingService.processOrderModify(event))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("terminal order");

        verify(orderRepository, never()).save(any());
    }

    @Test
    void processOrderModifyRejectsQuantityNotGreaterThanExecutedQuantity() {
        OrderEntity order = partiallyFilledOrder();
        OrderModifyEvent event = new OrderModifyEvent(
                5001L,
                1001L,
                ModifyType.QUANTITY,
                null,
                5L,
                LocalDateTime.of(2026, 5, 28, 10, 20, 0));
        when(orderRepository.findByOrderIdAndAccountIdForUpdate(5001L, 1001L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderEventProcessingService.processOrderModify(event))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("newQuantity");

        verify(orderRepository, never()).save(any());
    }

    @Test
    void processOrderCancelCancelsAcceptedOrder() {
        OrderEntity order = acceptedOrder();
        OrderCancelEvent event = new OrderCancelEvent(
                5001L,
                1001L,
                LocalDateTime.of(2026, 5, 28, 10, 25, 0));
        when(orderRepository.findByOrderIdAndAccountIdForUpdate(5001L, 1001L)).thenReturn(Optional.of(order));
        when(accountBalanceReferenceRepository.findById(1001L))
                .thenReturn(Optional.of(new AccountBalanceReferenceEntity(1001L, 9_000_000L, 9_000_000L)));

        orderEventProcessingService.processOrderCancel(event);

        assertThat(order.getCanceledQuantity()).isEqualTo(10L);
        assertThat(order.getRemainingQuantity()).isZero();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELED);
        assertThat(order.getCanceledAt()).isEqualTo(event.requestedAt());
        assertThat(order.getUpdatedAt()).isEqualTo(event.requestedAt());
        verify(orderRepository).save(order);

        ArgumentCaptor<OrderCancelResultEvent> eventCaptor = ArgumentCaptor.forClass(OrderCancelResultEvent.class);
        verify(orderCancelResultPublisher).publish(eventCaptor.capture());
        OrderCancelResultEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.eventType()).isEqualTo(OrderCancelResultType.ORDER_CANCEL_CONFIRMED);
        assertThat(publishedEvent.eventId()).isEqualTo("order-cancel-confirmed:5001");
        assertThat(publishedEvent.orderId()).isEqualTo(5001L);
        assertThat(publishedEvent.accountId()).isEqualTo(1001L);
        assertThat(publishedEvent.stockCode()).isEqualTo("005930");
        assertThat(publishedEvent.side()).isEqualTo(com.maesungan.onprem.event.order.OrderType.BUY);
        assertThat(publishedEvent.orderType()).isEqualTo(com.maesungan.onprem.event.order.PriceType.LIMIT);
        assertThat(publishedEvent.orderPrice()).isEqualTo(72000L);
        assertThat(publishedEvent.orderQuantity()).isEqualTo(10L);
        assertThat(publishedEvent.remainingQuantity()).isZero();
        assertThat(publishedEvent.canceledQuantity()).isEqualTo(10L);
        assertThat(publishedEvent.releasedAmount()).isEqualTo(720000L);
        assertThat(publishedEvent.updatedDeposit()).isEqualTo(9_000_000L);
        assertThat(publishedEvent.updatedAvailableBalance()).isEqualTo(9_720_000L);
        assertThat(publishedEvent.status()).isEqualTo(OrderCancelResultStatus.CANCELED);
        assertThat(publishedEvent.reason()).isNull();
        assertThat(publishedEvent.confirmedAt()).isEqualTo(event.requestedAt());
    }

    @Test
    void processOrderCancelMarksPartiallyFilledOrderAsPartiallyCanceled() {
        OrderEntity order = partiallyFilledOrder();
        OrderCancelEvent event = new OrderCancelEvent(
                5001L,
                1001L,
                LocalDateTime.of(2026, 5, 28, 10, 25, 0));
        when(orderRepository.findByOrderIdAndAccountIdForUpdate(5001L, 1001L)).thenReturn(Optional.of(order));
        when(accountBalanceReferenceRepository.findById(1001L))
                .thenReturn(Optional.of(new AccountBalanceReferenceEntity(1001L, 9_000_000L, 9_000_000L)));

        orderEventProcessingService.processOrderCancel(event);

        assertThat(order.getExecutedQuantity()).isEqualTo(5L);
        assertThat(order.getCanceledQuantity()).isEqualTo(5L);
        assertThat(order.getRemainingQuantity()).isZero();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PARTIALLY_CANCELED);
        verify(orderRepository).save(order);

        ArgumentCaptor<OrderCancelResultEvent> eventCaptor = ArgumentCaptor.forClass(OrderCancelResultEvent.class);
        verify(orderCancelResultPublisher).publish(eventCaptor.capture());
        OrderCancelResultEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.remainingQuantity()).isZero();
        assertThat(publishedEvent.canceledQuantity()).isEqualTo(5L);
        assertThat(publishedEvent.releasedAmount()).isEqualTo(360000L);
        assertThat(publishedEvent.updatedAvailableBalance()).isEqualTo(9_360_000L);
    }

    @Test
    void processOrderCancelRejectsTerminalOrder() {
        OrderEntity order = canceledOrder();
        OrderCancelEvent event = new OrderCancelEvent(
                5001L,
                1001L,
                LocalDateTime.of(2026, 5, 28, 10, 25, 0));
        when(orderRepository.findByOrderIdAndAccountIdForUpdate(5001L, 1001L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderEventProcessingService.processOrderCancel(event))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("terminal order");

        verify(orderRepository, never()).save(any());
        verifyNoInteractions(accountBalanceReferenceRepository, orderCancelResultPublisher);
    }

    private OrderRequestEvent orderRequestEvent() {
        return new OrderRequestEvent(
                5001L,
                1001L,
                "005930",
                "삼성전자",
                com.maesungan.onprem.event.order.OrderType.BUY,
                com.maesungan.onprem.event.order.PriceType.LIMIT,
                72000L,
                10L,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30));
    }

    private OrderEntity acceptedOrder() {
        return new OrderEntity(
                5001L,
                null,
                1001L,
                3001L,
                4001L,
                9001L,
                "005930",
                "삼성전자",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                10L,
                0L,
                0L,
                10L,
                OrderStatus.ACCEPTED,
                null,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30),
                LocalDateTime.of(2026, 5, 28, 10, 15, 30),
                null,
                null,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30)
        );
    }

    private OrderEntity partiallyFilledOrder() {
        return new OrderEntity(
                5001L,
                null,
                1001L,
                3001L,
                4001L,
                9001L,
                "005930",
                "삼성전자",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                10L,
                5L,
                0L,
                5L,
                OrderStatus.PARTIAL_FILLED,
                null,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30),
                LocalDateTime.of(2026, 5, 28, 10, 15, 30),
                null,
                null,
                LocalDateTime.of(2026, 5, 28, 10, 16, 2)
        );
    }

    private OrderEntity canceledOrder() {
        return new OrderEntity(
                5001L,
                null,
                1001L,
                3001L,
                4001L,
                9001L,
                "005930",
                "삼성전자",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                10L,
                0L,
                10L,
                0L,
                OrderStatus.CANCELED,
                null,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30),
                LocalDateTime.of(2026, 5, 28, 10, 15, 30),
                LocalDateTime.of(2026, 5, 28, 10, 25, 0),
                null,
                LocalDateTime.of(2026, 5, 28, 10, 25, 0)
        );
    }
}
