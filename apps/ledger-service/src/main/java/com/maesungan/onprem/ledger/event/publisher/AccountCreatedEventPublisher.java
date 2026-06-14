package com.maesungan.onprem.ledger.event.publisher;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.account.AccountCreatedEvent;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

@Component
public class AccountCreatedEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(AccountCreatedEventPublisher.class);

    private final KafkaTemplate<String, AccountCreatedEvent> kafkaTemplate;
    private final String topic;

    public AccountCreatedEventPublisher(
            KafkaTemplate<String, AccountCreatedEvent> kafkaTemplate,
            @Value("${account.kafka.topic:" + KafkaTopics.ACCOUNT_EVENT + "}") String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public CompletableFuture<SendResult<String, AccountCreatedEvent>> publish(AccountCreatedEvent event) {
        CompletableFuture<SendResult<String, AccountCreatedEvent>> future =
                kafkaTemplate.send(topic, String.valueOf(event.accountId()), event);
        future.whenComplete((result, exception) -> {
            if (exception != null) {
                log.error(
                        "Failed to publish account created event. requestId={}, memberId={}, userId={}, contestId={}, accountId={}",
                        event.requestId(),
                        event.memberId(),
                        event.userId(),
                        event.contestId(),
                        event.accountId(),
                        exception
                );
                return;
            }

            log.info(
                    "Published account created event. requestId={}, memberId={}, userId={}, contestId={}, accountId={}, topic={}",
                    event.requestId(),
                    event.memberId(),
                    event.userId(),
                    event.contestId(),
                    event.accountId(),
                    topic
            );
        });
        return future;
    }
}
