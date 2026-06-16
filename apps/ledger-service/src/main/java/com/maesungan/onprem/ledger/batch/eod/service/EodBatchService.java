package com.maesungan.onprem.ledger.batch.eod.service;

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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EodBatchService {

    private static final int RATE_SCALE = 6;

    private final EodBatchRunRepository eodBatchRunRepository;
    private final AccountBalanceRepository accountBalanceRepository;
    private final AccountDailySnapshotRepository accountDailySnapshotRepository;
    private final ReconciliationService reconciliationService;

    public EodBatchService(
            EodBatchRunRepository eodBatchRunRepository,
            AccountBalanceRepository accountBalanceRepository,
            AccountDailySnapshotRepository accountDailySnapshotRepository,
            ReconciliationService reconciliationService
    ) {
        this.eodBatchRunRepository = eodBatchRunRepository;
        this.accountBalanceRepository = accountBalanceRepository;
        this.accountDailySnapshotRepository = accountDailySnapshotRepository;
        this.reconciliationService = reconciliationService;
    }

    @Transactional
    public EodRunResponse run(LocalDate targetDate) {
        LocalDate resolvedTargetDate = resolveTargetDate(targetDate);
        if (eodBatchRunRepository.existsByTargetDateAndStatus(resolvedTargetDate, EodBatchStatus.RUNNING)) {
            throw new BusinessException(ErrorCode.EOD_BATCH_ALREADY_RUNNING);
        }

        LocalDateTime startedAt = LocalDateTime.now();
        EodBatchRun batchRun = eodBatchRunRepository.save(EodBatchRun.start(resolvedTargetDate, startedAt));

        try {
            long snapshotCount = createOrUpdateSnapshots(resolvedTargetDate, startedAt);
            ReconciliationResult reconciliationResult = reconciliationService.reconcile(resolvedTargetDate, batchRun);
            batchRun.complete(snapshotCount, reconciliationResult, LocalDateTime.now());
            return toRunResponse(batchRun);
        } catch (RuntimeException exception) {
            batchRun.fail(exception.getMessage(), LocalDateTime.now());
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public EodStatusResponse getStatus(LocalDate targetDate) {
        LocalDate resolvedTargetDate = resolveTargetDate(targetDate);
        EodBatchRun batchRun = eodBatchRunRepository.findTopByTargetDateOrderByStartedAtDesc(resolvedTargetDate)
                .orElseThrow(() -> new BusinessException(ErrorCode.EOD_BATCH_NOT_FOUND));
        return toStatusResponse(batchRun);
    }

    private long createOrUpdateSnapshots(LocalDate targetDate, LocalDateTime createdAt) {
        long snapshotCount = 0;
        for (AccountBalance accountBalance : accountBalanceRepository.findAll()) {
            createOrUpdateSnapshot(accountBalance, targetDate, createdAt);
            snapshotCount++;
        }
        return snapshotCount;
    }

    private AccountDailySnapshot createOrUpdateSnapshot(
            AccountBalance accountBalance,
            LocalDate targetDate,
            LocalDateTime createdAt
    ) {
        BigDecimal dailyReturnRate = calculateDailyReturnRate(accountBalance, targetDate);
        BigDecimal cumulativeReturnRate = calculateCumulativeReturnRate(accountBalance, targetDate);

        AccountDailySnapshot snapshot = accountDailySnapshotRepository
                .findByAccountIdAndSnapshotDate(accountBalance.getAccountId(), targetDate)
                .orElseGet(() -> AccountDailySnapshot.create(
                        accountBalance.getAccountId(),
                        targetDate,
                        accountBalance.getCashBalance(),
                        accountBalance.getStockEvaluationAmount(),
                        accountBalance.getTotalAsset(),
                        accountBalance.getRealizedPnl(),
                        accountBalance.getUnrealizedPnl(),
                        dailyReturnRate,
                        cumulativeReturnRate,
                        createdAt
                ));

        snapshot.update(
                accountBalance.getCashBalance(),
                accountBalance.getStockEvaluationAmount(),
                accountBalance.getTotalAsset(),
                accountBalance.getRealizedPnl(),
                accountBalance.getUnrealizedPnl(),
                dailyReturnRate,
                cumulativeReturnRate
        );
        return accountDailySnapshotRepository.save(snapshot);
    }

    private BigDecimal calculateDailyReturnRate(AccountBalance accountBalance, LocalDate targetDate) {
        return accountDailySnapshotRepository
                .findTopByAccountIdAndSnapshotDateLessThanOrderBySnapshotDateDesc(
                        accountBalance.getAccountId(),
                        targetDate
                )
                .map(previousSnapshot -> calculateRate(accountBalance.getTotalAsset(), previousSnapshot.getTotalAsset()))
                .orElse(BigDecimal.ZERO.setScale(RATE_SCALE, RoundingMode.HALF_UP));
    }

    private BigDecimal calculateCumulativeReturnRate(AccountBalance accountBalance, LocalDate targetDate) {
        return accountDailySnapshotRepository
                .findTopByAccountIdAndSnapshotDateLessThanOrderBySnapshotDateAsc(
                        accountBalance.getAccountId(),
                        targetDate
                )
                .map(firstSnapshot -> calculateRate(accountBalance.getTotalAsset(), firstSnapshot.getTotalAsset()))
                .orElse(BigDecimal.ZERO.setScale(RATE_SCALE, RoundingMode.HALF_UP));
    }

    private BigDecimal calculateRate(Long currentAsset, Long baseAsset) {
        if (baseAsset == null || baseAsset == 0) {
            return BigDecimal.ZERO.setScale(RATE_SCALE, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(currentAsset - baseAsset)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(baseAsset), RATE_SCALE, RoundingMode.HALF_UP);
    }

    private LocalDate resolveTargetDate(LocalDate targetDate) {
        if (targetDate == null) {
            return LocalDate.now();
        }
        return targetDate;
    }

    private EodRunResponse toRunResponse(EodBatchRun batchRun) {
        return new EodRunResponse(
                batchRun.getId(),
                batchRun.getTargetDate(),
                batchRun.getStatus(),
                batchRun.getStartedAt()
        );
    }

    private EodStatusResponse toStatusResponse(EodBatchRun batchRun) {
        return new EodStatusResponse(
                batchRun.getId(),
                batchRun.getTargetDate(),
                batchRun.getStatus(),
                batchRun.getStartedAt(),
                batchRun.getCompletedAt(),
                batchRun.getSnapshotCount(),
                batchRun.getReconciliationResult(),
                batchRun.getErrorMessage()
        );
    }
}
