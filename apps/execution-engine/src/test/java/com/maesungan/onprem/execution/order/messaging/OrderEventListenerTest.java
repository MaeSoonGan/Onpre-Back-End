package com.maesungan.onprem.execution.order.messaging;

import com.maesungan.onprem.event.order.ModifyType;
import com.maesungan.onprem.event.order.OrderCancelEvent;
import com.maesungan.onprem.event.order.OrderModifyEvent;
import com.maesungan.onprem.event.order.OrderRequestEvent;
import com.maesungan.onprem.event.order.OrderType;
import com.maesungan.onprem.event.order.PriceType;
import com.maesungan.onprem.execution.order.service.OrderEventProcessingService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class OrderEventListenerTest {

    private final OrderEventProcessingService orderEventProcessingService = mock(OrderEventProcessingService.class);
    private final OrderEventListener orderEventListener = new OrderEventListener(orderEventProcessingService);

    @Test
    void orderRequestEventIsDelegatedToProcessingService() {
        OrderRequestEvent event = new OrderRequestEvent(
                5001L,
                1001L,
                "005930",
                "삼성전자",
                OrderType.BUY,
                PriceType.LIMIT,
                72000L,
                10L,
                LocalDateTime.of(2026, 5, 28, 10, 15, 30));

        orderEventListener.listenOrderRequest(event);

        verify(orderEventProcessingService).processOrderRequest(event);
    }

    @Test
    void orderModifyEventIsDelegatedToProcessingService() {
        OrderModifyEvent event = new OrderModifyEvent(
                5001L,
                1001L,
                ModifyType.PRICE,
                71500L,
                null,
                LocalDateTime.of(2026, 5, 28, 10, 20, 0));

        orderEventListener.listenOrderModify(event);

        verify(orderEventProcessingService).processOrderModify(event);
    }

    @Test
    void orderCancelEventIsDelegatedToProcessingService() {
        OrderCancelEvent event = new OrderCancelEvent(
                5001L,
                1001L,
                LocalDateTime.of(2026, 5, 28, 10, 25, 0));

        orderEventListener.listenOrderCancel(event);

        verify(orderEventProcessingService).processOrderCancel(event);
    }
}
