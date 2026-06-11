package com.maesungan.onprem.ledger.event.publisher;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.maesungan.onprem.event.ExecutionConfirmedEvent;
import com.maesungan.onprem.event.KafkaTopics;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.kafka.core.KafkaTemplate;

@ExtendWith(MockitoExtension.class)
class ExecutionConfirmedEventPublisherTest {

    @Mock
    private KafkaTemplate<String, ExecutionConfirmedEvent> kafkaTemplate;

    private ExecutionConfirmedEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new ExecutionConfirmedEventPublisher(kafkaTemplate);
    }

    @Test
    void publishSendsExecutionConfirmedEvent() {
        ExecutionConfirmedEvent event = new ExecutionConfirmedEvent(
                8001L,
                5001L,
                1001L,
                "005930",
                "Samsung Electronics",
                "BUY",
                72_000L,
                6L,
                432_000L,
                9_568_000L,
                9_280_000L,
                106L,
                71_520L,
                LocalDateTime.of(2026, 5, 28, 10, 16, 5)
        );
        given(kafkaTemplate.send(KafkaTopics.EXECUTION_CONFIRMED, "5001", event))
                .willReturn(CompletableFuture.completedFuture(null));

        publisher.publish(event);

        then(kafkaTemplate).should()
                .send(KafkaTopics.EXECUTION_CONFIRMED, "5001", event);
    }
}
