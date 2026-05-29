package com.maesungan.onprem.ledger.batch.eod.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.ledger.account.entity.AccountBalance;
import com.maesungan.onprem.ledger.account.repository.AccountBalanceRepository;
import com.maesungan.onprem.ledger.batch.eod.dto.EodRunResponse;
import com.maesungan.onprem.ledger.batch.eod.dto.EodStatusResponse;
import com.maesungan.onprem.ledger.batch.eod.entity.EodBatchRun;
import com.maesungan.onprem.ledger.batch.eod.entity.EodBatchStatus;
import com.maesungan.onprem.ledger.batch.eod.entity.ReconciliationResult;
import com.maesungan.onprem.ledger.batch.eod.repository.EodBatchRunRepository;
import com.maesungan.onprem.ledger.pnl.entity.AccountDailySnapshot;
import com.maesungan.onprem.ledger.pnl.repository.AccountDailySnapshotRepository;
import com.maesungan.onprem.ledger.reconciliation.service.ReconciliationService;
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
class EodBatchServiceTest {

    @Mock
    private EodBatchRunRepository eodBatchRunRepository;

    @Mock
    private AccountBalanceRepository accountBalanceRepository;

    @Mock
    private AccountDailySnapshotRepository accountDailySnapshotRepository;

    @Mock
    private ReconciliationService reconciliationService;

    private EodBatchService eodBatchService;

    @BeforeEach
    void setUp() {
        eodBatchService = new EodBatchService(
                eodBatchRunRepository,
                accountBalanceRepository,
                accountDailySnapshotRepository,
                reconciliationService
        );
    }

    @Test
    void runCreatesSnapshotsAndCompletesBatch() {
        LocalDate targetDate = LocalDate.of(2026, 5, 29);
        AccountBalance accountBalance = accountBalance(1001L, 10_000_000L, 5_000_000L, 15_000_000L);
        AccountDailySnapshot previousSnapshot = snapshot(1001L, LocalDate.of(2026, 5, 28), 12_000_000L);

        given(eodBatchRunRepository.existsByTargetDateAndStatus(targetDate, EodBatchStatus.RUNNING))
                .willReturn(false);
        given(eodBatchRunRepository.save(any(EodBatchRun.class)))
                .willAnswer(invocation -> {
                    EodBatchRun batchRun = invocation.getArgument(0);
                    ReflectionTestUtils.setField(batchRun, "id", 301L);
                    return batchRun;
                });
        given(accountBalanceRepository.findAll()).willReturn(List.of(accountBalance));
        given(accountDailySnapshotRepository.findTopByAccountIdAndSnapshotDateLessThanOrderBySnapshotDateDesc(
                1001L,
                targetDate
        )).willReturn(Optional.of(previousSnapshot));
        given(accountDailySnapshotRepository.findTopByAccountIdAndSnapshotDateLessThanOrderBySnapshotDateAsc(
                1001L,
                targetDate
        )).willReturn(Optional.of(previousSnapshot));
        given(accountDailySnapshotRepository.findByAccountIdAndSnapshotDate(1001L, targetDate))
                .willReturn(Optional.empty());
        given(accountDailySnapshotRepository.save(any(AccountDailySnapshot.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(reconciliationService.reconcile(any(LocalDate.class), any(EodBatchRun.class)))
                .willReturn(ReconciliationResult.OK);

        EodRunResponse response = eodBatchService.run(targetDate);

        assertThat(response.batchId()).isEqualTo(301L);
        assertThat(response.targetDate()).isEqualTo(targetDate);
        assertThat(response.status()).isEqualTo(EodBatchStatus.COMPLETED);
        verify(accountDailySnapshotRepository).save(any(AccountDailySnapshot.class));
    }

    @Test
    void runThrowsWhenBatchIsAlreadyRunning() {
        LocalDate targetDate = LocalDate.of(2026, 5, 29);
        given(eodBatchRunRepository.existsByTargetDateAndStatus(targetDate, EodBatchStatus.RUNNING))
                .willReturn(true);

        assertThatThrownBy(() -> eodBatchService.run(targetDate))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.EOD_BATCH_ALREADY_RUNNING);
    }

    @Test
    void getStatusThrowsWhenBatchNotFound() {
        LocalDate targetDate = LocalDate.of(2026, 5, 29);
        given(eodBatchRunRepository.findTopByTargetDateOrderByStartedAtDesc(targetDate))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> eodBatchService.getStatus(targetDate))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.EOD_BATCH_NOT_FOUND);
    }

    @Test
    void getStatusReturnsLatestBatch() {
        LocalDate targetDate = LocalDate.of(2026, 5, 29);
        EodBatchRun batchRun = EodBatchRun.start(targetDate, targetDate.atTime(15, 35));
        batchRun.complete(10L, ReconciliationResult.OK, targetDate.atTime(15, 37));
        ReflectionTestUtils.setField(batchRun, "id", 301L);
        given(eodBatchRunRepository.findTopByTargetDateOrderByStartedAtDesc(targetDate))
                .willReturn(Optional.of(batchRun));

        EodStatusResponse response = eodBatchService.getStatus(targetDate);

        assertThat(response.batchId()).isEqualTo(301L);
        assertThat(response.status()).isEqualTo(EodBatchStatus.COMPLETED);
        assertThat(response.snapshotCount()).isEqualTo(10L);
        assertThat(response.reconciliationResult()).isEqualTo(ReconciliationResult.OK);
    }

    private AccountBalance accountBalance(
            Long accountId,
            Long cashBalance,
            Long stockEvaluationAmount,
            Long totalAsset
    ) {
        try {
            var constructor = AccountBalance.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            AccountBalance accountBalance = constructor.newInstance();
            ReflectionTestUtils.setField(accountBalance, "accountId", accountId);
            ReflectionTestUtils.setField(accountBalance, "cashBalance", cashBalance);
            ReflectionTestUtils.setField(accountBalance, "stockEvaluationAmount", stockEvaluationAmount);
            ReflectionTestUtils.setField(accountBalance, "totalAsset", totalAsset);
            ReflectionTestUtils.setField(accountBalance, "realizedPnl", 1_000L);
            ReflectionTestUtils.setField(accountBalance, "unrealizedPnl", 2_000L);
            return accountBalance;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private AccountDailySnapshot snapshot(Long accountId, LocalDate snapshotDate, Long totalAsset) {
        return AccountDailySnapshot.create(
                accountId,
                snapshotDate,
                0L,
                0L,
                totalAsset,
                0L,
                0L,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                snapshotDate.atStartOfDay()
        );
    }
}
