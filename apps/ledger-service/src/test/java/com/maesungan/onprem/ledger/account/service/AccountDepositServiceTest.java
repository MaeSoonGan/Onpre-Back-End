package com.maesungan.onprem.ledger.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.ledger.account.dto.AccountDepositRequest;
import com.maesungan.onprem.ledger.account.dto.AccountDepositResponse;
import com.maesungan.onprem.ledger.account.entity.Account;
import com.maesungan.onprem.ledger.account.entity.AccountBalance;
import com.maesungan.onprem.ledger.account.repository.AccountBalanceRepository;
import com.maesungan.onprem.ledger.account.repository.AccountRepository;
import com.maesungan.onprem.ledger.transaction.entity.AccountTransaction;
import com.maesungan.onprem.ledger.transaction.entity.TransactionType;
import com.maesungan.onprem.ledger.transaction.repository.AccountTransactionRepository;
import java.math.BigDecimal;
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
class AccountDepositServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountBalanceRepository accountBalanceRepository;

    @Mock
    private AccountTransactionRepository accountTransactionRepository;

    private AccountDepositService accountDepositService;

    @BeforeEach
    void setUp() {
        accountDepositService = new AccountDepositService(
                accountRepository,
                accountBalanceRepository,
                accountTransactionRepository
        );
    }

    @Test
    void depositIncreasesBalanceAndCreatesTransaction() {
        Long accountId = 1001L;
        Long amount = 50_000_000L;
        Account account = account(accountId, 1L, 0L);
        AccountBalance accountBalance = accountBalance(accountId, 10_000_000L, 9_000_000L, 25_000_000L);

        given(accountRepository.findById(accountId)).willReturn(Optional.of(account));
        given(accountBalanceRepository.findByAccountIdForUpdate(accountId)).willReturn(Optional.of(accountBalance));
        given(accountTransactionRepository.save(any(AccountTransaction.class))).willAnswer(invocation -> {
            AccountTransaction transaction = invocation.getArgument(0);
            ReflectionTestUtils.setField(transaction, "id", 9001L);
            return transaction;
        });

        AccountDepositResponse response = accountDepositService.deposit(
                accountId,
                new AccountDepositRequest(amount, "초기 자금 충전")
        );

        assertThat(response.accountId()).isEqualTo(accountId);
        assertThat(response.depositedAmount()).isEqualTo(amount);
        assertThat(response.balanceAfter()).isEqualTo(60_000_000L);
        assertThat(response.transactionId()).isEqualTo(9001L);
        assertThat(response.processedAt()).isNotNull();
        assertThat(accountBalance.getCashBalance()).isEqualTo(60_000_000L);
        assertThat(accountBalance.getAvailableCash()).isEqualTo(59_000_000L);
        assertThat(accountBalance.getTotalAsset()).isEqualTo(75_000_000L);

        ArgumentCaptor<AccountTransaction> transactionCaptor = ArgumentCaptor.forClass(AccountTransaction.class);
        verify(accountTransactionRepository).save(transactionCaptor.capture());
        AccountTransaction transaction = transactionCaptor.getValue();
        assertThat(transaction.getType()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(transaction.getAmount()).isEqualTo(amount);
        assertThat(transaction.getBalanceAfter()).isEqualTo(60_000_000L);
    }

    @Test
    void depositThrowsWhenAmountIsNotPositive() {
        assertThatThrownBy(() -> accountDepositService.deposit(1001L, new AccountDepositRequest(0L, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_DEPOSIT_AMOUNT);
    }

    @Test
    void depositThrowsWhenAccountNotFound() {
        Long accountId = 9999L;
        given(accountRepository.findById(accountId)).willReturn(Optional.empty());

        assertThatThrownBy(() -> accountDepositService.deposit(accountId, new AccountDepositRequest(1_000L, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
    }

    @Test
    void depositThrowsWhenBalanceNotFound() {
        Long accountId = 1001L;
        given(accountRepository.findById(accountId)).willReturn(Optional.of(account(accountId, 1L, 0L)));
        given(accountBalanceRepository.findByAccountIdForUpdate(accountId)).willReturn(Optional.empty());

        assertThatThrownBy(() -> accountDepositService.deposit(accountId, new AccountDepositRequest(1_000L, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_BALANCE_NOT_FOUND);
    }

    private Account account(Long accountId, Long memberId, Long contestId) {
        try {
            var constructor = Account.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            Account account = constructor.newInstance();
            ReflectionTestUtils.setField(account, "id", accountId);
            ReflectionTestUtils.setField(account, "memberId", memberId);
            ReflectionTestUtils.setField(account, "contestId", contestId);
            return account;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private AccountBalance accountBalance(Long accountId, Long cashBalance, Long availableCash, Long totalAsset) {
        try {
            var constructor = AccountBalance.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            AccountBalance accountBalance = constructor.newInstance();
            ReflectionTestUtils.setField(accountBalance, "accountId", accountId);
            ReflectionTestUtils.setField(accountBalance, "cashBalance", cashBalance);
            ReflectionTestUtils.setField(accountBalance, "marginUsed", 1_000_000L);
            ReflectionTestUtils.setField(accountBalance, "availableCash", availableCash);
            ReflectionTestUtils.setField(accountBalance, "stockEvaluationAmount", 15_000_000L);
            ReflectionTestUtils.setField(accountBalance, "totalAsset", totalAsset);
            ReflectionTestUtils.setField(accountBalance, "realizedPnl", 0L);
            ReflectionTestUtils.setField(accountBalance, "unrealizedPnl", 0L);
            ReflectionTestUtils.setField(accountBalance, "profitAmount", 0L);
            ReflectionTestUtils.setField(accountBalance, "profitRate", BigDecimal.ZERO);
            ReflectionTestUtils.setField(accountBalance, "version", 0L);
            ReflectionTestUtils.setField(accountBalance, "updatedAt", LocalDateTime.of(2026, 5, 29, 10, 0));
            return accountBalance;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
