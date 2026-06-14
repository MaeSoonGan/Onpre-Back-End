package com.maesungan.onprem.ledger.contest.participation.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.event.contest.participation.ContestParticipationEvent;
import com.maesungan.onprem.event.contest.participation.ContestParticipationEventType;
import com.maesungan.onprem.event.contest.participation.ContestParticipationStatus;
import com.maesungan.onprem.ledger.account.dto.AccountCreateRequest;
import com.maesungan.onprem.ledger.account.dto.AccountResponse;
import com.maesungan.onprem.ledger.account.service.AccountCreateService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContestParticipationAccountServiceTest {

    @Mock
    private AccountCreateService accountCreateService;

    private ContestParticipationAccountService service;

    @BeforeEach
    void setUp() {
        service = new ContestParticipationAccountService(accountCreateService);
    }

    @Test
    void createContestAccountCreatesAccountFromParticipationEvent() {
        ContestParticipationEvent event = event(10L);
        org.mockito.BDDMockito.given(accountCreateService.createAccount(org.mockito.ArgumentMatchers.any(AccountCreateRequest.class)))
                .willReturn(new AccountResponse(
                        1001L,
                        56L,
                        10L,
                        "CONTEST",
                        "ACTIVE",
                        1_000_000L,
                        LocalDateTime.of(2026, 6, 14, 16, 1)
                ));

        service.createContestAccount(event);

        ArgumentCaptor<AccountCreateRequest> requestCaptor = ArgumentCaptor.forClass(AccountCreateRequest.class);
        verify(accountCreateService).createAccount(requestCaptor.capture());
        AccountCreateRequest request = requestCaptor.getValue();
        org.assertj.core.api.Assertions.assertThat(request.memberId()).isEqualTo(56L);
        org.assertj.core.api.Assertions.assertThat(request.userId()).isEqualTo("testtest");
        org.assertj.core.api.Assertions.assertThat(request.contestId()).isEqualTo(10L);
    }

    @Test
    void createContestAccountIgnoresDuplicateAccount() {
        ContestParticipationEvent event = event(10L);
        org.mockito.BDDMockito.given(accountCreateService.createAccount(org.mockito.ArgumentMatchers.any(AccountCreateRequest.class)))
                .willThrow(new BusinessException(ErrorCode.ACCOUNT_ALREADY_EXISTS));

        service.createContestAccount(event);

        verify(accountCreateService).createAccount(org.mockito.ArgumentMatchers.any(AccountCreateRequest.class));
    }

    @Test
    void createContestAccountRejectsBasicContestId() {
        ContestParticipationEvent event = event(0L);

        assertThatThrownBy(() -> service.createContestAccount(event))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST);

        verify(accountCreateService, never()).createAccount(org.mockito.ArgumentMatchers.any());
    }

    private ContestParticipationEvent event(Long contestId) {
        return new ContestParticipationEvent(
                ContestParticipationEventType.CONTEST_PARTICIPATION_CONFIRMED,
                "request-1",
                ContestParticipationStatus.CONFIRMED,
                56L,
                "testtest",
                contestId,
                LocalDateTime.of(2026, 6, 14, 16, 1)
        );
    }
}
