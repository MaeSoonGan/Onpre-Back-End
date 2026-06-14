package com.maesungan.onprem.ledger.contest.messaging;

import com.maesungan.onprem.event.contest.ContestEvent;
import com.maesungan.onprem.ledger.contest.service.ContestEventSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class ContestEventListener {

    private static final Logger log = LoggerFactory.getLogger(ContestEventListener.class);

    private static final String CONTEST_EVENT_VALUE_TYPE =
            "spring.json.value.default.type=com.maesungan.onprem.event.contest.ContestEvent";
    private static final String TRUSTED_PACKAGES =
            "spring.json.trusted.packages=com.maesungan.onprem.event.*";
    private static final String USE_TYPE_HEADERS =
            "spring.json.use.type.headers=false";

    private final ContestEventSyncService contestEventSyncService;

    public ContestEventListener(ContestEventSyncService contestEventSyncService) {
        this.contestEventSyncService = contestEventSyncService;
    }

    @KafkaListener(
            id = "ledger-contest-event-listener",
            topics = "${contest.kafka.topic:contest.event}",
            groupId = "${contest.kafka.consumer.group-id:onprem-contest-sync}",
            properties = {
                    CONTEST_EVENT_VALUE_TYPE,
                    TRUSTED_PACKAGES,
                    USE_TYPE_HEADERS
            }
    )
    public void listenContestEvent(@Payload ContestEvent event) {
        try {
            log.info("Received contest event. eventType={}, contestId={}", event.eventType(), event.contestId());
            contestEventSyncService.sync(event);
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to sync contest event. eventType={}, contestId={}",
                    event == null ? null : event.eventType(),
                    event == null ? null : event.contestId(),
                    exception
            );
            throw exception;
        }
    }
}
