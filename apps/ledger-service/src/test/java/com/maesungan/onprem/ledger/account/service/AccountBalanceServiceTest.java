package com.maesungan.onprem.ledger.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.ledger.account.dto.AccountBalanceResponse;
import com.maesungan.onprem.ledger.account.entity.AccountBalance;
import com.maesungan.onprem.ledger.account.repository.AccountBalanceRepository;
import com.maesungan.onprem.ledger.account.repository.AccountRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AccountBalanceServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountBalanceRepository accountBalanceRepository;

    private AccountBalanceService accountBalanceService;

    @BeforeEach
    void setUp() {
        accountBalanceService = new AccountBalanceService(accountRepository, accountBalanceRepository);
    }

    @Test
    void getAccountBalanceReturnsBalance() {
        Long accountId = 1001L;
        LocalDateTime updatedAt = LocalDateTime.of(2026, 5, 29, 10, 0);
        AccountBalance accountBalance = accountBalance(
                accountId,
                10_000_000L,
                720_000L,
                9_280_000L,
                15_400_000L,
                25_400_000L,
                updatedAt
        );

        given(accountRepository.existsById(accountId)).willReturn(true);
        given(accountBalanceRepository.findById(accountId)).willReturn(Optional.of(accountBalance));

        AccountBalanceResponse response = accountBalanceService.getAccountBalance(accountId);

        assertThat(response.accountId()).isEqualTo(accountId);
        assertThat(response.deposit()).isEqualTo(10_000_000L);
        assertThat(response.marginUsed()).isEqualTo(720_000L);
        assertThat(response.availableBalance()).isEqualTo(9_280_000L);
        assertThat(response.totalEvaluation()).isEqualTo(15_400_000L);
        assertThat(response.totalAsset()).isEqualTo(25_400_000L);
        assertThat(response.updatedAt()).isEqualTo(updatedAt);
    }

    @Test
    void getAccountBalanceThrowsWhenAccountNotFound() {
        Long accountId = 9999L;
        given(accountRepository.existsById(accountId)).willReturn(false);

        assertThatThrownBy(() -> accountBalanceService.getAccountBalance(accountId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
    }

    @Test
    void getAccountBalanceThrowsWhenBalanceNotFound() {
        Long accountId = 1001L;
        given(accountRepository.existsById(accountId)).willReturn(true);
        given(accountBalanceRepository.findById(accountId)).willReturn(Optional.empty());

        assertThatThrownBy(() -> accountBalanceService.getAccountBalance(accountId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_BALANCE_NOT_FOUND);
    }

    private AccountBalance accountBalance(
            Long accountId,
            Long cashBalance,
            Long marginUsed,
            Long availableCash,
            Long stockEvaluationAmount,
            Long totalAsset,
            LocalDateTime updatedAt
    ) {
        try {
            var constructor = AccountBalance.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            AccountBalance accountBalance = constructor.newInstance();
            ReflectionTestUtils.setField(accountBalance, "accountId", accountId);
            ReflectionTestUtils.setField(accountBalance, "cashBalance", cashBalance);
            ReflectionTestUtils.setField(accountBalance, "marginUsed", marginUsed);
            ReflectionTestUtils.setField(accountBalance, "availableCash", availableCash);
            ReflectionTestUtils.setField(accountBalance, "stockEvaluationAmount", stockEvaluationAmount);
            ReflectionTestUtils.setField(accountBalance, "totalAsset", totalAsset);
            ReflectionTestUtils.setField(accountBalance, "updatedAt", updatedAt);
            return accountBalance;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
