package com.maesungan.onprem.ledger.contest.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.maesungan.onprem.event.contest.ContestEvent;
import com.maesungan.onprem.event.contest.ContestEventType;
import com.maesungan.onprem.ledger.contest.entity.Contest;
import com.maesungan.onprem.ledger.contest.repository.ContestRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContestEventSyncServiceTest {

    @Mock
    private ContestRepository contestRepository;

    private ContestEventSyncService contestEventSyncService;

    @BeforeEach
    void setUp() {
        contestEventSyncService = new ContestEventSyncService(contestRepository);
    }

    @Test
    void syncCreatedEventCreatesContestSnapshot() {
        ContestEvent event = contestEvent(
                ContestEventType.CONTEST_CREATED,
                10L,
                "June Contest",
                "OPEN",
                1_000_000L,
                LocalDateTime.of(2026, 6, 14, 9, 0),
                LocalDateTime.of(2026, 6, 30, 18, 0),
                LocalDateTime.of(2026, 6, 14, 8, 30),
                LocalDateTime.of(2026, 6, 14, 8, 30)
        );
        given(contestRepository.findById(10L)).willReturn(Optional.empty());

        contestEventSyncService.sync(event);

        ArgumentCaptor<Contest> contestCaptor = ArgumentCaptor.forClass(Contest.class);
        verify(contestRepository).save(contestCaptor.capture());
        Contest savedContest = contestCaptor.getValue();
        assertThat(savedContest.getContestId()).isEqualTo(10L);
        assertThat(savedContest.getTitle()).isEqualTo("June Contest");
        assertThat(savedContest.getStatus()).isEqualTo("READY");
        assertThat(savedContest.getInitialCash()).isEqualTo(1_000_000L);
        assertThat(savedContest.getUpdatedAt()).isEqualTo(LocalDateTime.of(2026, 6, 14, 8, 30));
    }

    @Test
    void syncUpdatedEventUpdatesExistingSnapshot() {
        Contest existingContest = Contest.from(contestEvent(
                ContestEventType.CONTEST_CREATED,
                10L,
                "June Contest",
                "OPEN",
                1_000_000L,
                LocalDateTime.of(2026, 6, 14, 9, 0),
                LocalDateTime.of(2026, 6, 30, 18, 0),
                LocalDateTime.of(2026, 6, 14, 8, 30),
                LocalDateTime.of(2026, 6, 14, 8, 30)
        ), LocalDateTime.of(2026, 6, 14, 8, 30));
        ContestEvent event = contestEvent(
                ContestEventType.CONTEST_UPDATED,
                10L,
                "Updated Contest",
                "RUNNING",
                2_000_000L,
                LocalDateTime.of(2026, 6, 14, 9, 0),
                LocalDateTime.of(2026, 7, 1, 18, 0),
                LocalDateTime.of(2026, 6, 14, 8, 30),
                LocalDateTime.of(2026, 6, 15, 8, 30)
        );
        given(contestRepository.findById(10L)).willReturn(Optional.of(existingContest));

        contestEventSyncService.sync(event);

        verify(contestRepository).save(existingContest);
        assertThat(existingContest.getTitle()).isEqualTo("Updated Contest");
        assertThat(existingContest.getStatus()).isEqualTo("ACTIVE");
        assertThat(existingContest.getInitialCash()).isEqualTo(2_000_000L);
        assertThat(existingContest.getUpdatedAt()).isEqualTo(LocalDateTime.of(2026, 6, 15, 8, 30));
    }

    @Test
    void syncStaleEventDoesNotOverwriteNewerSnapshot() {
        Contest existingContest = Contest.from(contestEvent(
                ContestEventType.CONTEST_CREATED,
                10L,
                "Current Contest",
                "RUNNING",
                1_000_000L,
                LocalDateTime.of(2026, 6, 14, 9, 0),
                LocalDateTime.of(2026, 6, 30, 18, 0),
                LocalDateTime.of(2026, 6, 14, 8, 30),
                LocalDateTime.of(2026, 6, 16, 8, 30)
        ), LocalDateTime.of(2026, 6, 16, 8, 30));
        ContestEvent staleEvent = contestEvent(
                ContestEventType.CONTEST_UPDATED,
                10L,
                "Stale Contest",
                "OPEN",
                500_000L,
                LocalDateTime.of(2026, 6, 14, 9, 0),
                LocalDateTime.of(2026, 6, 30, 18, 0),
                LocalDateTime.of(2026, 6, 14, 8, 30),
                LocalDateTime.of(2026, 6, 15, 8, 30)
        );
        given(contestRepository.findById(10L)).willReturn(Optional.of(existingContest));

        contestEventSyncService.sync(staleEvent);

        verify(contestRepository, never()).save(any(Contest.class));
        assertThat(existingContest.getTitle()).isEqualTo("Current Contest");
        assertThat(existingContest.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void syncClosedEventMarksExistingSnapshotClosed() {
        Contest existingContest = Contest.from(contestEvent(
                ContestEventType.CONTEST_CREATED,
                10L,
                "June Contest",
                "RUNNING",
                1_000_000L,
                LocalDateTime.of(2026, 6, 14, 9, 0),
                LocalDateTime.of(2026, 6, 30, 18, 0),
                LocalDateTime.of(2026, 6, 14, 8, 30),
                LocalDateTime.of(2026, 6, 15, 8, 30)
        ), LocalDateTime.of(2026, 6, 15, 8, 30));
        ContestEvent event = contestEvent(
                ContestEventType.CONTEST_CLOSED,
                10L,
                null,
                null,
                null,
                null,
                LocalDateTime.of(2026, 6, 20, 18, 0),
                null,
                LocalDateTime.of(2026, 6, 20, 18, 0)
        );
        given(contestRepository.findById(10L)).willReturn(Optional.of(existingContest));

        contestEventSyncService.sync(event);

        verify(contestRepository).save(existingContest);
        assertThat(existingContest.getStatus()).isEqualTo("ENDED");
        assertThat(existingContest.getEndsAt()).isEqualTo(LocalDateTime.of(2026, 6, 20, 18, 0));
    }

    @Test
    void syncDeletedEventWithoutExistingSnapshotAndSnapshotFieldsIsIgnored() {
        ContestEvent event = contestEvent(
                ContestEventType.CONTEST_DELETED,
                10L,
                null,
                null,
                null,
                null,
                null,
                null,
                LocalDateTime.of(2026, 6, 20, 18, 0)
        );
        given(contestRepository.findById(10L)).willReturn(Optional.empty());

        contestEventSyncService.sync(event);

        verify(contestRepository, never()).save(any(Contest.class));
    }

    private ContestEvent contestEvent(
            ContestEventType eventType,
            Long contestId,
            String title,
            String status,
            Long initialCash,
            LocalDateTime startsAt,
            LocalDateTime endsAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        return new ContestEvent(
                eventType,
                contestId,
                title,
                status,
                initialCash,
                startsAt,
                endsAt,
                createdAt,
                updatedAt
        );
    }
}
