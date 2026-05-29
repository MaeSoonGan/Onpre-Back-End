package com.maesungan.onprem.ledger.event.publisher;

import com.maesungan.onprem.event.ExecutionConfirmedEvent;
import com.maesungan.onprem.event.KafkaTopics;
import java.util.concurrent.CompletableFuture;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

@Component
public class ExecutionConfirmedEventPublisher {

    private final KafkaTemplate<String, ExecutionConfirmedEvent> kafkaTemplate;

    public ExecutionConfirmedEventPublisher(KafkaTemplate<String, ExecutionConfirmedEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, ExecutionConfirmedEvent>> publish(ExecutionConfirmedEvent event) {
        return kafkaTemplate.send(KafkaTopics.EXECUTION_CONFIRMED, String.valueOf(event.orderId()), event);
    }
}
