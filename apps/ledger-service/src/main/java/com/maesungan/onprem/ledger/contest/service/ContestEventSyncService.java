package com.maesungan.onprem.ledger.contest.service;

import com.maesungan.onprem.event.contest.ContestEvent;
import com.maesungan.onprem.event.contest.ContestEventType;
import com.maesungan.onprem.ledger.contest.entity.Contest;
import com.maesungan.onprem.ledger.contest.repository.ContestRepository;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ContestEventSyncService {

    private static final Logger log = LoggerFactory.getLogger(ContestEventSyncService.class);

    private static final String CLOSED_STATUS = "ENDED";
    private static final String DELETED_STATUS = "CANCELED";

    private final ContestRepository contestRepository;

    public ContestEventSyncService(ContestRepository contestRepository) {
        this.contestRepository = contestRepository;
    }

    @Transactional
    public void sync(ContestEvent event) {
        validate(event);

        Contest contest = contestRepository.findById(event.contestId()).orElse(null);
        if (contest != null && contest.isNewerThan(event)) {
            log.info(
                    "Ignored stale contest event. eventType={}, contestId={}, eventUpdatedAt={}, currentUpdatedAt={}",
                    event.eventType(),
                    event.contestId(),
                    event.updatedAt(),
                    contest.getUpdatedAt()
            );
            return;
        }

        LocalDateTime syncedAt = LocalDateTime.now();
        Contest updatedContest = switch (event.eventType()) {
            case CONTEST_CREATED, CONTEST_UPDATED -> upsert(contest, event, syncedAt);
            case CONTEST_CLOSED -> markStatus(contest, event, CLOSED_STATUS, syncedAt);
            case CONTEST_DELETED -> markStatus(contest, event, DELETED_STATUS, syncedAt);
        };

        if (updatedContest == null) {
            return;
        }
        contestRepository.save(updatedContest);
        log.info(
                "Synced contest event. eventType={}, contestId={}, status={}, updatedAt={}",
                event.eventType(),
                updatedContest.getContestId(),
                updatedContest.getStatus(),
                updatedContest.getUpdatedAt()
        );
    }

    private Contest upsert(Contest contest, ContestEvent event, LocalDateTime syncedAt) {
        if (contest == null) {
            return Contest.from(event, syncedAt);
        }
        contest.applySnapshot(event, syncedAt);
        return contest;
    }

    private Contest markStatus(Contest contest, ContestEvent event, String defaultStatus, LocalDateTime syncedAt) {
        if (contest == null && !hasCreatableSnapshot(event)) {
            log.warn(
                    "Ignored contest status event without existing snapshot. eventType={}, contestId={}, status={}",
                    event.eventType(),
                    event.contestId(),
                    event.status()
            );
            return null;
        }
        Contest target = contest == null ? Contest.from(event, syncedAt) : contest;
        String status = StringUtils.hasText(event.status()) ? event.status() : defaultStatus;
        target.markStatus(status, event, syncedAt);
        return target;
    }

    private void validate(ContestEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Contest event must not be null.");
        }
        if (event.eventType() == null) {
            throw new IllegalArgumentException("Contest eventType must not be null.");
        }
        if (event.contestId() == null) {
            throw new IllegalArgumentException("Contest contestId must not be null.");
        }
        if (requiresSnapshot(event.eventType())) {
            if (!StringUtils.hasText(event.title())) {
                throw new IllegalArgumentException("Contest title must not be blank.");
            }
            if (!StringUtils.hasText(event.status())) {
                throw new IllegalArgumentException("Contest status must not be blank.");
            }
            if (event.initialCash() == null) {
                throw new IllegalArgumentException("Contest initialCash must not be null.");
            }
        }
    }

    private boolean requiresSnapshot(ContestEventType eventType) {
        return eventType == ContestEventType.CONTEST_CREATED
                || eventType == ContestEventType.CONTEST_UPDATED;
    }

    private boolean hasCreatableSnapshot(ContestEvent event) {
        return StringUtils.hasText(event.title())
                && event.initialCash() != null;
    }
}
