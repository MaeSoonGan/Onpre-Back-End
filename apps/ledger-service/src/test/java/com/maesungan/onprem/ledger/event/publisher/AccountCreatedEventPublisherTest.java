package com.maesungan.onprem.ledger.event.publisher;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.maesungan.onprem.event.KafkaTopics;
import com.maesungan.onprem.event.account.AccountCreatedEvent;
import com.maesungan.onprem.event.account.AccountEventStatus;
import com.maesungan.onprem.event.account.AccountEventType;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

@ExtendWith(MockitoExtension.class)
class AccountCreatedEventPublisherTest {

    @Mock
    private KafkaTemplate<String, AccountCreatedEvent> kafkaTemplate;

    private AccountCreatedEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new AccountCreatedEventPublisher(kafkaTemplate, KafkaTopics.ACCOUNT_EVENT);
    }

    @Test
    void publishSendsAccountCreatedEvent() {
        AccountCreatedEvent event = new AccountCreatedEvent(
                AccountEventType.CONTEST_ACCOUNT_CREATED,
                "request-1",
                AccountEventStatus.SUCCESS,
                1L,
                "testtest",
                10L,
                1001L,
                1_000_000L,
                1_000_000L,
                LocalDateTime.of(2026, 6, 14, 16, 1)
        );
        given(kafkaTemplate.send(KafkaTopics.ACCOUNT_EVENT, "1001", event))
                .willReturn(CompletableFuture.completedFuture(null));

        publisher.publish(event);

        then(kafkaTemplate).should()
                .send(KafkaTopics.ACCOUNT_EVENT, "1001", event);
    }
}
