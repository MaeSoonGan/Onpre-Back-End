package com.maesungan.onprem.execution.execution.messaging;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.execution.ExecutionResultEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.concurrent.CompletableFuture;

@Component
public class ExecutionResultPublisher {

    private static final Logger log = LoggerFactory.getLogger(ExecutionResultPublisher.class);

    private final KafkaTemplate<String, ExecutionResultEvent> kafkaTemplate;

    public ExecutionResultPublisher(KafkaTemplate<String, ExecutionResultEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, ExecutionResultEvent>> publish(ExecutionResultEvent event) {
        validate(event);

        String key = String.valueOf(event.orderId());
        CompletableFuture<SendResult<String, ExecutionResultEvent>> future =
                kafkaTemplate.send(KafkaTopics.EXECUTION_RESULT, key, event);

        future.whenComplete((result, exception) -> {
            if (exception != null) {
                log.error(
                        "Failed to publish execution result event. executionId={}, orderId={}",
                        event.executionId(),
                        event.orderId(),
                        exception
                );
                return;
            }
            log.info(
                    "Published execution result event. executionId={}, orderId={}, topic={}",
                    event.executionId(),
                    event.orderId(),
                    KafkaTopics.EXECUTION_RESULT
            );
        });

        return future;
    }

    private void validate(ExecutionResultEvent event) {
        requireNotNull(event.executionId(), "executionId");
        requireNotNull(event.orderId(), "orderId");
        requireNotNull(event.accountId(), "accountId");
        requireText(event.stockCode(), "stockCode");
        requireText(event.stockName(), "stockName");
        requireNotNull(event.orderType(), "orderType");
        requirePositive(event.executedPrice(), "executedPrice");
        requirePositive(event.executedQuantity(), "executedQuantity");
        requirePositive(event.executedAmount(), "executedAmount");
        requireNotNegative(event.remainQuantity(), "remainQuantity");
        requireNotNull(event.orderStatus(), "orderStatus");
        requireNotNull(event.executedAt(), "executedAt");
    }

    private void requireNotNull(Object value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }

    private void requireText(String value, String fieldName) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }

    private void requirePositive(Long value, String fieldName) {
        requireNotNull(value, fieldName);
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be positive.");
        }
    }

    private void requireNotNegative(Long value, String fieldName) {
        requireNotNull(value, fieldName);
        if (value < 0) {
            throw new IllegalArgumentException(fieldName + " must not be negative.");
        }
    }
}
