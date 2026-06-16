package com.maesungan.onprem.ledger.event.publisher;

import com.maesungan.onprem.event.ExecutionConfirmedEvent;
import com.maesungan.onprem.event.KafkaTopics;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

@Component
public class ExecutionConfirmedEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ExecutionConfirmedEventPublisher.class);

    private final KafkaTemplate<String, ExecutionConfirmedEvent> kafkaTemplate;

    public ExecutionConfirmedEventPublisher(KafkaTemplate<String, ExecutionConfirmedEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, ExecutionConfirmedEvent>> publish(ExecutionConfirmedEvent event) {
        CompletableFuture<SendResult<String, ExecutionConfirmedEvent>> future =
                kafkaTemplate.send(KafkaTopics.EXECUTION_CONFIRMED, String.valueOf(event.orderId()), event);
        future.whenComplete((result, exception) -> {
            if (exception != null) {
                log.error(
                        "Failed to publish execution confirmed event. executionId={}, orderId={}, accountId={}",
                        event.executionId(),
                        event.orderId(),
                        event.accountId(),
                        exception
                );
                return;
            }

            log.info(
                    "Published execution confirmed event. executionId={}, orderId={}, accountId={}",
                    event.executionId(),
                    event.orderId(),
                    event.accountId()
            );
        });
        return future;
    }
}
