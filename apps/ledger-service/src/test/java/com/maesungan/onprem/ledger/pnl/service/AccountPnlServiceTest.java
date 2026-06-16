package com.maesungan.onprem.ledger.pnl.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.ledger.account.entity.AccountBalance;
import com.maesungan.onprem.ledger.account.repository.AccountBalanceRepository;
import com.maesungan.onprem.ledger.account.repository.AccountRepository;
import com.maesungan.onprem.ledger.holding.entity.Holding;
import com.maesungan.onprem.ledger.holding.repository.HoldingRepository;
import com.maesungan.onprem.ledger.pnl.dto.AccountPnlResponse;
import com.maesungan.onprem.ledger.pnl.entity.AccountDailySnapshot;
import com.maesungan.onprem.ledger.pnl.repository.AccountDailySnapshotRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AccountPnlServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountBalanceRepository accountBalanceRepository;

    @Mock
    private AccountDailySnapshotRepository accountDailySnapshotRepository;

    @Mock
    private HoldingRepository holdingRepository;

    private AccountPnlService accountPnlService;

    @BeforeEach
    void setUp() {
        accountPnlService = new AccountPnlService(
                accountRepository,
                accountBalanceRepository,
                accountDailySnapshotRepository,
                holdingRepository
        );
    }

    @Test
    void getPnlReturnsPnlAnalysis() {
        Long accountId = 1001L;
        LocalDate startDate = LocalDate.of(2026, 5, 26);
        LocalDate endDate = LocalDate.of(2026, 5, 27);
        given(accountRepository.existsById(accountId)).willReturn(true);
        given(accountBalanceRepository.findById(accountId)).willReturn(Optional.of(accountBalance(
                accountId,
                52_350_000L,
                1_200_000L,
                1_150_000L,
                2_350_000L
        )));
        given(accountDailySnapshotRepository.findSnapshots(accountId, startDate, endDate)).willReturn(List.of(
                snapshot(LocalDate.of(2026, 5, 26), 50_000_000L, "-0.19", "0.00"),
                snapshot(LocalDate.of(2026, 5, 27), 52_100_000L, "0.48", "4.20")
        ));
        given(holdingRepository.findByAccountIdAndQuantityGreaterThanOrderByStockCodeAsc(accountId, 0L))
                .willReturn(List.of(holding("005930", "삼성전자", 1_500_000L, 24_000_000L)));

        AccountPnlResponse response = accountPnlService.getPnl(accountId, startDate, endDate);

        assertThat(response.accountId()).isEqualTo(accountId);
        assertThat(response.initialAsset()).isEqualTo(50_000_000L);
        assertThat(response.currentAsset()).isEqualTo(52_350_000L);
        assertThat(response.totalPnl()).isEqualTo(2_350_000L);
        assertThat(response.totalPnlRate()).isEqualByComparingTo("4.70");
        assertThat(response.realizedPnl()).isEqualTo(1_200_000L);
        assertThat(response.unrealizedPnl()).isEqualTo(1_150_000L);
        assertThat(response.dailyPnl()).hasSize(2);
        assertThat(response.stockPnl()).hasSize(1);
        assertThat(response.stockPnl().get(0).pnlRate()).isEqualByComparingTo("6.25");
    }

    @Test
    void getPnlThrowsWhenAccountNotFound() {
        Long accountId = 9999L;
        given(accountRepository.existsById(accountId)).willReturn(false);

        assertThatThrownBy(() -> accountPnlService.getPnl(accountId, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
    }

    @Test
    void getPnlThrowsWhenDateRangeIsInvalid() {
        assertThatThrownBy(() -> accountPnlService.getPnl(
                1001L,
                LocalDate.of(2026, 5, 28),
                LocalDate.of(2026, 5, 1)
        ))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST);
    }

    private AccountBalance accountBalance(
            Long accountId,
            Long totalAsset,
            Long realizedPnl,
            Long unrealizedPnl,
            Long profitAmount
    ) {
        try {
            var constructor = AccountBalance.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            AccountBalance accountBalance = constructor.newInstance();
            ReflectionTestUtils.setField(accountBalance, "accountId", accountId);
            ReflectionTestUtils.setField(accountBalance, "totalAsset", totalAsset);
            ReflectionTestUtils.setField(accountBalance, "realizedPnl", realizedPnl);
            ReflectionTestUtils.setField(accountBalance, "unrealizedPnl", unrealizedPnl);
            ReflectionTestUtils.setField(accountBalance, "profitAmount", profitAmount);
            return accountBalance;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private AccountDailySnapshot snapshot(
            LocalDate snapshotDate,
            Long totalAsset,
            String dailyReturnRate,
            String cumulativeReturnRate
    ) {
        try {
            var constructor = AccountDailySnapshot.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            AccountDailySnapshot snapshot = constructor.newInstance();
            ReflectionTestUtils.setField(snapshot, "snapshotDate", snapshotDate);
            ReflectionTestUtils.setField(snapshot, "totalAsset", totalAsset);
            ReflectionTestUtils.setField(snapshot, "dailyReturnRate", new BigDecimal(dailyReturnRate));
            ReflectionTestUtils.setField(snapshot, "cumulativeReturnRate", new BigDecimal(cumulativeReturnRate));
            return snapshot;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private Holding holding(String stockCode, String stockName, Long realizedPnl, Long totalBuyAmount) {
        try {
            var constructor = Holding.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            Holding holding = constructor.newInstance();
            ReflectionTestUtils.setField(holding, "stockCode", stockCode);
            ReflectionTestUtils.setField(holding, "stockName", stockName);
            ReflectionTestUtils.setField(holding, "realizedPnl", realizedPnl);
            ReflectionTestUtils.setField(holding, "totalBuyAmount", totalBuyAmount);
            return holding;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
