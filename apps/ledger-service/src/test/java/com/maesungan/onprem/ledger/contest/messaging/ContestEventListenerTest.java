package com.maesungan.onprem.ledger.contest.messaging;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

import com.maesungan.onprem.event.contest.ContestEvent;
import com.maesungan.onprem.event.contest.ContestEventType;
import com.maesungan.onprem.ledger.contest.service.ContestEventSyncService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContestEventListenerTest {

    @Mock
    private ContestEventSyncService contestEventSyncService;

    private ContestEventListener contestEventListener;

    @BeforeEach
    void setUp() {
        contestEventListener = new ContestEventListener(contestEventSyncService);
    }

    @Test
    void listenContestEventDelegatesToSyncService() {
        ContestEvent event = new ContestEvent(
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

        contestEventListener.listenContestEvent(event);

        verify(contestEventSyncService).sync(event);
    }

    @Test
    void listenContestEventRethrowsSyncException() {
        ContestEvent event = new ContestEvent(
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
        org.mockito.BDDMockito.willThrow(new IllegalStateException("sync failed"))
                .given(contestEventSyncService)
                .sync(event);

        assertThatThrownBy(() -> contestEventListener.listenContestEvent(event))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("sync failed");
    }
}
