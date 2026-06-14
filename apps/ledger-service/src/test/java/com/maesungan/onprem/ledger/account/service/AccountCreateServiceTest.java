package com.maesungan.onprem.ledger.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.event.account.AccountCreatedEvent;
import com.maesungan.onprem.event.account.AccountEventType;
import com.maesungan.onprem.event.contest.ContestEvent;
import com.maesungan.onprem.event.contest.ContestEventType;
import com.maesungan.onprem.ledger.account.dto.AccountCreateRequest;
import com.maesungan.onprem.ledger.account.dto.AccountResponse;
import com.maesungan.onprem.ledger.account.entity.Account;
import com.maesungan.onprem.ledger.account.entity.AccountBalance;
import com.maesungan.onprem.ledger.account.repository.AccountBalanceRepository;
import com.maesungan.onprem.ledger.account.repository.AccountRepository;
import com.maesungan.onprem.ledger.contest.entity.Contest;
import com.maesungan.onprem.ledger.contest.repository.ContestRepository;
import com.maesungan.onprem.ledger.event.publisher.AccountCreatedEventPublisher;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AccountCreateServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountBalanceRepository accountBalanceRepository;

    @Mock
    private ContestRepository contestRepository;

    @Mock
    private AccountCreatedEventPublisher accountCreatedEventPublisher;

    private AccountCreateService accountCreateService;

    @BeforeEach
    void setUp() {
        accountCreateService = new AccountCreateService(
                accountRepository,
                accountBalanceRepository,
                contestRepository,
                accountCreatedEventPublisher,
                10_000_000L
        );
    }

    @Test
    void createBasicAccountCreatesAccountAndInitialBalance() {
        given(accountRepository.existsByMemberIdAndContestId(1L, 0L)).willReturn(false);
        given(accountRepository.save(any(Account.class))).willAnswer(invocation -> {
            Account account = invocation.getArgument(0);
            ReflectionTestUtils.setField(account, "id", 1001L);
            return account;
        });

        AccountResponse response = accountCreateService.createAccount(new AccountCreateRequest(1L, "user01", 0L));

        assertThat(response.accountId()).isEqualTo(1001L);
        assertThat(response.memberId()).isEqualTo(1L);
        assertThat(response.contestId()).isEqualTo(0L);
        assertThat(response.accountType()).isEqualTo("BASIC");
        assertThat(response.initialCash()).isEqualTo(10_000_000L);

        ArgumentCaptor<AccountBalance> balanceCaptor = ArgumentCaptor.forClass(AccountBalance.class);
        verify(accountBalanceRepository).save(balanceCaptor.capture());
        AccountBalance savedBalance = balanceCaptor.getValue();
        assertThat(savedBalance.getAccountId()).isEqualTo(1001L);
        assertThat(savedBalance.getCashBalance()).isEqualTo(10_000_000L);
        assertThat(savedBalance.getAvailableCash()).isEqualTo(10_000_000L);
        assertThat(savedBalance.getTotalAsset()).isEqualTo(10_000_000L);

        ArgumentCaptor<AccountCreatedEvent> eventCaptor = ArgumentCaptor.forClass(AccountCreatedEvent.class);
        verify(accountCreatedEventPublisher).publish(eventCaptor.capture());
        AccountCreatedEvent event = eventCaptor.getValue();
        assertThat(event.eventType()).isEqualTo(AccountEventType.BASIC_ACCOUNT_CREATED);
        assertThat(event.memberId()).isEqualTo(1L);
        assertThat(event.userId()).isEqualTo("user01");
        assertThat(event.contestId()).isEqualTo(0L);
        assertThat(event.accountId()).isEqualTo(1001L);
        assertThat(event.initialCash()).isEqualTo(10_000_000L);
        assertThat(event.availableCash()).isEqualTo(10_000_000L);
    }

    @Test
    void createContestAccountUsesContestInitialCash() {
        Contest contest = contest(10L, "ACTIVE", 5_000_000L);
        given(accountRepository.existsByMemberIdAndContestId(1L, 10L)).willReturn(false);
        given(contestRepository.findById(10L)).willReturn(Optional.of(contest));
        given(accountRepository.save(any(Account.class))).willAnswer(invocation -> {
            Account account = invocation.getArgument(0);
            ReflectionTestUtils.setField(account, "id", 2001L);
            return account;
        });

        AccountResponse response = accountCreateService.createAccount(new AccountCreateRequest(1L, "user01", 10L));

        assertThat(response.accountId()).isEqualTo(2001L);
        assertThat(response.accountType()).isEqualTo("CONTEST");
        assertThat(response.initialCash()).isEqualTo(5_000_000L);

        ArgumentCaptor<AccountBalance> balanceCaptor = ArgumentCaptor.forClass(AccountBalance.class);
        verify(accountBalanceRepository).save(balanceCaptor.capture());
        assertThat(balanceCaptor.getValue().getCashBalance()).isEqualTo(5_000_000L);

        ArgumentCaptor<AccountCreatedEvent> eventCaptor = ArgumentCaptor.forClass(AccountCreatedEvent.class);
        verify(accountCreatedEventPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().eventType()).isEqualTo(AccountEventType.CONTEST_ACCOUNT_CREATED);
        assertThat(eventCaptor.getValue().initialCash()).isEqualTo(5_000_000L);
    }

    @Test
    void createAccountThrowsWhenMemberContestAccountAlreadyExists() {
        given(accountRepository.existsByMemberIdAndContestId(1L, 0L)).willReturn(true);

        assertThatThrownBy(() -> accountCreateService.createAccount(new AccountCreateRequest(1L, "user01", 0L)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_ALREADY_EXISTS);

        verify(accountRepository, never()).save(any(Account.class));
        verify(accountBalanceRepository, never()).save(any(AccountBalance.class));
        verify(accountCreatedEventPublisher, never()).publish(any(AccountCreatedEvent.class));
    }

    @Test
    void createContestAccountThrowsWhenContestNotFound() {
        given(accountRepository.existsByMemberIdAndContestId(1L, 10L)).willReturn(false);
        given(contestRepository.findById(10L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> accountCreateService.createAccount(new AccountCreateRequest(1L, "user01", 10L)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONTEST_NOT_FOUND);
    }

    @Test
    void createContestAccountThrowsWhenContestIsNotJoinable() {
        Contest contest = contest(10L, "ENDED", 5_000_000L);
        given(accountRepository.existsByMemberIdAndContestId(1L, 10L)).willReturn(false);
        given(contestRepository.findById(10L)).willReturn(Optional.of(contest));

        assertThatThrownBy(() -> accountCreateService.createAccount(new AccountCreateRequest(1L, "user01", 10L)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONTEST_NOT_JOINABLE);
    }

    @Test
    void getAccountFindsByMemberIdAndContestId() {
        Account account = Account.create(1L, 10L, LocalDateTime.of(2026, 6, 14, 9, 0));
        ReflectionTestUtils.setField(account, "id", 2001L);
        AccountBalance balance = AccountBalance.initialize(2001L, 5_000_000L, LocalDateTime.of(2026, 6, 14, 9, 0));
        given(accountRepository.findByMemberIdAndContestId(1L, 10L)).willReturn(Optional.of(account));
        given(accountBalanceRepository.findById(2001L)).willReturn(Optional.of(balance));

        AccountResponse response = accountCreateService.getAccount(1L, 10L);

        assertThat(response.accountId()).isEqualTo(2001L);
        assertThat(response.memberId()).isEqualTo(1L);
        assertThat(response.contestId()).isEqualTo(10L);
        assertThat(response.initialCash()).isEqualTo(5_000_000L);
    }

    private Contest contest(Long contestId, String status, Long initialCash) {
        LocalDateTime now = LocalDateTime.now();
        return Contest.from(new ContestEvent(
                ContestEventType.CONTEST_CREATED,
                contestId,
                "Contest",
                status,
                initialCash,
                now.minusDays(1),
                now.plusDays(1),
                now.minusDays(2),
                now.minusDays(1)
        ), now);
    }
}
