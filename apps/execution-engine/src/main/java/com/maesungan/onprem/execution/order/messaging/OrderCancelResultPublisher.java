package com.maesungan.onprem.execution.order.messaging;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.order.OrderCancelResultEvent;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class OrderCancelResultPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderCancelResultPublisher.class);

    private final KafkaTemplate<String, OrderCancelResultEvent> kafkaTemplate;

    public OrderCancelResultPublisher(KafkaTemplate<String, OrderCancelResultEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, OrderCancelResultEvent>> publish(OrderCancelResultEvent event) {
        validate(event);

        String key = String.valueOf(event.orderId());
        CompletableFuture<SendResult<String, OrderCancelResultEvent>> future =
                kafkaTemplate.send(KafkaTopics.ORDER_CANCEL_RESULT, key, event);

        future.whenComplete((result, exception) -> {
            if (exception != null) {
                log.error(
                        "Failed to publish order cancel result event. eventId={}, orderId={}, accountId={}",
                        event.eventId(),
                        event.orderId(),
                        event.accountId(),
                        exception
                );
                return;
            }
            log.info(
                    "Published order cancel result event. eventId={}, orderId={}, accountId={}, topic={}",
                    event.eventId(),
                    event.orderId(),
                    event.accountId(),
                    KafkaTopics.ORDER_CANCEL_RESULT
            );
        });

        return future;
    }

    private void validate(OrderCancelResultEvent event) {
        requireNotNull(event.eventType(), "eventType");
        requireText(event.eventId(), "eventId");
        requireNotNull(event.orderId(), "orderId");
        requireNotNull(event.accountId(), "accountId");
        requireNotNull(event.side(), "side");
        requireNotNegative(event.releasedAmount(), "releasedAmount");
        requireNotNull(event.updatedDeposit(), "updatedDeposit");
        requireNotNull(event.updatedAvailableBalance(), "updatedAvailableBalance");
        requireNotNull(event.status(), "status");
        requireNotNull(event.confirmedAt(), "confirmedAt");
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

    private void requireNotNegative(Long value, String fieldName) {
        requireNotNull(value, fieldName);
        if (value < 0) {
            throw new IllegalArgumentException(fieldName + " must not be negative.");
        }
    }
}
