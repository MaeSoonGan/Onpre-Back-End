package com.maesungan.onprem.ledger.account.service;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.event.account.AccountCreatedEvent;
import com.maesungan.onprem.event.account.AccountEventStatus;
import com.maesungan.onprem.event.account.AccountEventType;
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
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class AccountCreateService {

    private static final long BASIC_CONTEST_ID = 0L;
    private static final Set<String> JOINABLE_CONTEST_STATUSES = Set.of("READY", "ACTIVE");

    private final AccountRepository accountRepository;
    private final AccountBalanceRepository accountBalanceRepository;
    private final ContestRepository contestRepository;
    private final AccountCreatedEventPublisher accountCreatedEventPublisher;
    private final Long basicAccountInitialCash;

    public AccountCreateService(
            AccountRepository accountRepository,
            AccountBalanceRepository accountBalanceRepository,
            ContestRepository contestRepository,
            AccountCreatedEventPublisher accountCreatedEventPublisher,
            @Value("${ledger.account.basic-initial-cash:10000000}") Long basicAccountInitialCash
    ) {
        this.accountRepository = accountRepository;
        this.accountBalanceRepository = accountBalanceRepository;
        this.contestRepository = contestRepository;
        this.accountCreatedEventPublisher = accountCreatedEventPublisher;
        this.basicAccountInitialCash = basicAccountInitialCash;
    }

    @Transactional
    public AccountResponse createAccount(AccountCreateRequest request) {
        validateRequest(request);

        if (accountRepository.existsByMemberIdAndContestId(request.memberId(), request.contestId())) {
            throw new BusinessException(ErrorCode.ACCOUNT_ALREADY_EXISTS);
        }

        LocalDateTime now = LocalDateTime.now();
        Long initialCash = resolveInitialCash(request.contestId(), now);
        Account savedAccount = accountRepository.save(Account.create(request.memberId(), request.contestId(), now));
        AccountBalance accountBalance = AccountBalance.initialize(savedAccount.getId(), initialCash, now);
        accountBalanceRepository.save(accountBalance);
        publishCreatedAfterCommit(toCreatedEvent(request, savedAccount, accountBalance, initialCash));

        return toResponse(savedAccount, initialCash);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(Long memberId, Long contestId) {
        if (memberId == null || contestId == null || contestId < 0) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }

        Account account = accountRepository.findByMemberIdAndContestId(memberId, contestId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND));
        AccountBalance accountBalance = accountBalanceRepository.findById(account.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_BALANCE_NOT_FOUND));
        return toResponse(account, accountBalance.getCashBalance());
    }

    private Long resolveInitialCash(Long contestId, LocalDateTime now) {
        if (contestId == BASIC_CONTEST_ID) {
            return basicAccountInitialCash;
        }

        Contest contest = contestRepository.findById(contestId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONTEST_NOT_FOUND));
        validateJoinableContest(contest, now);
        return contest.getInitialCash();
    }

    private void validateJoinableContest(Contest contest, LocalDateTime now) {
        if (contest.getInitialCash() == null || contest.getInitialCash() < 0) {
            throw new BusinessException(ErrorCode.CONTEST_NOT_JOINABLE);
        }
        if (!JOINABLE_CONTEST_STATUSES.contains(contest.getStatus())) {
            throw new BusinessException(ErrorCode.CONTEST_NOT_JOINABLE);
        }
        if (contest.getStartsAt() != null && now.isBefore(contest.getStartsAt())) {
            throw new BusinessException(ErrorCode.CONTEST_NOT_JOINABLE);
        }
        if (contest.getEndsAt() != null && now.isAfter(contest.getEndsAt())) {
            throw new BusinessException(ErrorCode.CONTEST_NOT_JOINABLE);
        }
    }

    private void validateRequest(AccountCreateRequest request) {
        if (request == null || request.memberId() == null || request.contestId() == null || request.contestId() < 0) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    private AccountCreatedEvent toCreatedEvent(
            AccountCreateRequest request,
            Account account,
            AccountBalance accountBalance,
            Long initialCash
    ) {
        return new AccountCreatedEvent(
                Long.valueOf(BASIC_CONTEST_ID).equals(account.getContestId())
                        ? AccountEventType.BASIC_ACCOUNT_CREATED
                        : AccountEventType.CONTEST_ACCOUNT_CREATED,
                UUID.randomUUID().toString(),
                AccountEventStatus.SUCCESS,
                account.getMemberId(),
                request.userId(),
                account.getContestId(),
                account.getId(),
                initialCash,
                accountBalance.getAvailableCash(),
                account.getCreatedAt()
        );
    }

    private void publishCreatedAfterCommit(AccountCreatedEvent event) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            accountCreatedEventPublisher.publish(event);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                accountCreatedEventPublisher.publish(event);
            }
        });
    }

    private AccountResponse toResponse(Account account, Long initialCash) {
        return new AccountResponse(
                account.getId(),
                account.getMemberId(),
                account.getContestId(),
                account.getAccountType(),
                account.getStatus(),
                initialCash,
                account.getCreatedAt()
        );
    }
}
