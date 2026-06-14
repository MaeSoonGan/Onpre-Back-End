package com.maesungan.onprem.ledger.contest.participation.messaging;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

import com.maesungan.onprem.event.contest.participation.ContestParticipationEvent;
import com.maesungan.onprem.event.contest.participation.ContestParticipationEventType;
import com.maesungan.onprem.event.contest.participation.ContestParticipationStatus;
import com.maesungan.onprem.ledger.contest.participation.service.ContestParticipationAccountService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContestParticipationEventListenerTest {

    @Mock
    private ContestParticipationAccountService contestParticipationAccountService;

    private ContestParticipationEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new ContestParticipationEventListener(contestParticipationAccountService);
    }

    @Test
    void listenContestParticipationEventDelegatesToService() {
        ContestParticipationEvent event = event();

        listener.listenContestParticipationEvent(event);

        verify(contestParticipationAccountService).createContestAccount(event);
    }

    @Test
    void listenContestParticipationEventRethrowsServiceException() {
        ContestParticipationEvent event = event();
        org.mockito.BDDMockito.willThrow(new IllegalStateException("account failed"))
                .given(contestParticipationAccountService)
                .createContestAccount(event);

        assertThatThrownBy(() -> listener.listenContestParticipationEvent(event))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("account failed");
    }

    private ContestParticipationEvent event() {
        return new ContestParticipationEvent(
                ContestParticipationEventType.CONTEST_PARTICIPATION_CONFIRMED,
                "request-1",
                ContestParticipationStatus.CONFIRMED,
                56L,
                "testtest",
                10L,
                LocalDateTime.of(2026, 6, 14, 16, 1)
        );
    }
}
