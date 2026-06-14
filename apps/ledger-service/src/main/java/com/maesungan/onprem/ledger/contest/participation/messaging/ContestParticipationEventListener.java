package com.maesungan.onprem.ledger.contest.participation.messaging;

import com.maesungan.onprem.event.contest.participation.ContestParticipationEvent;
import com.maesungan.onprem.ledger.contest.participation.service.ContestParticipationAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class ContestParticipationEventListener {

    private static final Logger log = LoggerFactory.getLogger(ContestParticipationEventListener.class);

    private static final String CONTEST_PARTICIPATION_EVENT_VALUE_TYPE =
            "spring.json.value.default.type=com.maesungan.onprem.event.contest.participation.ContestParticipationEvent";
    private static final String TRUSTED_PACKAGES =
            "spring.json.trusted.packages=com.maesungan.onprem.event.*";
    private static final String USE_TYPE_HEADERS =
            "spring.json.use.type.headers=false";

    private final ContestParticipationAccountService contestParticipationAccountService;

    public ContestParticipationEventListener(ContestParticipationAccountService contestParticipationAccountService) {
        this.contestParticipationAccountService = contestParticipationAccountService;
    }

    @KafkaListener(
            id = "ledger-contest-participation-event-listener",
            topics = "${contest.participation.kafka.topic:contest.participation.event}",
            groupId = "${contest.participation.kafka.consumer.group-id:onprem-contest-participation-account}",
            properties = {
                    CONTEST_PARTICIPATION_EVENT_VALUE_TYPE,
                    TRUSTED_PACKAGES,
                    USE_TYPE_HEADERS
            }
    )
    public void listenContestParticipationEvent(@Payload ContestParticipationEvent event) {
        try {
            log.info(
                    "Received contest participation event. eventType={}, status={}, requestId={}, memberId={}, userId={}, contestId={}",
                    event == null ? null : event.eventType(),
                    event == null ? null : event.status(),
                    event == null ? null : event.requestId(),
                    event == null ? null : event.memberId(),
                    event == null ? null : event.userId(),
                    event == null ? null : event.contestId()
            );
            contestParticipationAccountService.createContestAccount(event);
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to process contest participation event. eventType={}, status={}, requestId={}, memberId={}, userId={}, contestId={}",
                    event == null ? null : event.eventType(),
                    event == null ? null : event.status(),
                    event == null ? null : event.requestId(),
                    event == null ? null : event.memberId(),
                    event == null ? null : event.userId(),
                    event == null ? null : event.contestId(),
                    exception
            );
            throw exception;
        }
    }
}
