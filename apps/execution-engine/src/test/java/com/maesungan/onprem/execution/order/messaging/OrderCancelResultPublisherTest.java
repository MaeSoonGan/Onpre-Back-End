package com.maesungan.onprem.execution.order.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.order.OrderCancelResultEvent;
import com.maesungan.onprem.event.order.OrderCancelResultStatus;
import com.maesungan.onprem.event.order.OrderCancelResultType;
import com.maesungan.onprem.event.order.OrderType;
import com.maesungan.onprem.event.order.PriceType;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

class OrderCancelResultPublisherTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, OrderCancelResultEvent> kafkaTemplate = mock(KafkaTemplate.class);
    private final OrderCancelResultPublisher publisher = new OrderCancelResultPublisher(kafkaTemplate);

    @Test
    void publishSendsOrderCancelResultEventWithOrderIdKey() {
        OrderCancelResultEvent event = event();
        CompletableFuture<SendResult<String, OrderCancelResultEvent>> future = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send(KafkaTopics.ORDER_CANCEL_RESULT, "990018", event)).thenReturn(future);

        CompletableFuture<?> result = publisher.publish(event);

        assertThat(result).isSameAs(future);
        verify(kafkaTemplate).send(KafkaTopics.ORDER_CANCEL_RESULT, "990018", event);
    }

    private OrderCancelResultEvent event() {
        return new OrderCancelResultEvent(
                OrderCancelResultType.ORDER_CANCEL_CONFIRMED,
                "order-cancel-confirmed:990018",
                990018L,
                3020L,
                "005930",
                "Samsung Electronics",
                OrderType.BUY,
                PriceType.LIMIT,
                336250L,
                3L,
                0L,
                2L,
                672500L,
                9663500L,
                9663500L,
                OrderCancelResultStatus.CANCELED,
                null,
                LocalDateTime.of(2026, 6, 15, 11, 20)
        );
    }
}
