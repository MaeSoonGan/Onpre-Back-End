package com.maesungan.onprem.execution.execution.messaging;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.execution.ExecutionResultEvent;
import com.maesungan.onprem.event.order.OrderStatus;
import com.maesungan.onprem.event.order.OrderType;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExecutionResultPublisherTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, ExecutionResultEvent> kafkaTemplate = mock(KafkaTemplate.class);
    private final ExecutionResultPublisher executionResultPublisher = new ExecutionResultPublisher(kafkaTemplate);

    @Test
    void publishSendsExecutionResultEventWithOrderIdKey() {
        ExecutionResultEvent event = executionResultEvent();
        CompletableFuture<SendResult<String, ExecutionResultEvent>> future = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send(KafkaTopics.EXECUTION_RESULT, "5001", event)).thenReturn(future);

        CompletableFuture<?> result = executionResultPublisher.publish(event);

        assertThat(result).isSameAs(future);
        verify(kafkaTemplate).send(KafkaTopics.EXECUTION_RESULT, "5001", event);
    }

    @Test
    void publishRejectsInvalidEvent() {
        ExecutionResultEvent event = new ExecutionResultEvent(
                null,
                5001L,
                1001L,
                "005930",
                "삼성전자",
                OrderType.BUY,
                72000L,
                6L,
                432000L,
                4L,
                OrderStatus.PARTIAL_FILLED,
                LocalDateTime.of(2026, 5, 28, 10, 16, 2)
        );

        assertThatThrownBy(() -> executionResultPublisher.publish(event))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("executionId");
    }

    private ExecutionResultEvent executionResultEvent() {
        return new ExecutionResultEvent(
                8001L,
                5001L,
                1001L,
                "005930",
                "삼성전자",
                OrderType.BUY,
                72000L,
                6L,
                432000L,
                4L,
                OrderStatus.PARTIAL_FILLED,
                LocalDateTime.of(2026, 5, 28, 10, 16, 2)
        );
    }
}
