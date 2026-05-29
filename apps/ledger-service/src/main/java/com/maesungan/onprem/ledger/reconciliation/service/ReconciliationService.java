package com.maesungan.onprem.ledger.reconciliation.service;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.ledger.batch.eod.entity.EodBatchRun;
import com.maesungan.onprem.ledger.batch.eod.entity.ReconciliationResult;
import com.maesungan.onprem.ledger.batch.eod.repository.EodBatchRunRepository;
import com.maesungan.onprem.ledger.reconciliation.dto.ReconciliationBreakResponse;
import com.maesungan.onprem.ledger.reconciliation.dto.ReconciliationResponse;
import com.maesungan.onprem.ledger.reconciliation.entity.ReconciliationBreak;
import com.maesungan.onprem.ledger.reconciliation.entity.ReconciliationBreakStatus;
import com.maesungan.onprem.ledger.reconciliation.entity.ReconciliationBreakType;
import com.maesungan.onprem.ledger.reconciliation.repository.ReconciliationBreakRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReconciliationService {

    private final EntityManager entityManager;
    private final ReconciliationBreakRepository reconciliationBreakRepository;
    private final EodBatchRunRepository eodBatchRunRepository;

    public ReconciliationService(
            EntityManager entityManager,
            ReconciliationBreakRepository reconciliationBreakRepository,
            EodBatchRunRepository eodBatchRunRepository
    ) {
        this.entityManager = entityManager;
        this.reconciliationBreakRepository = reconciliationBreakRepository;
        this.eodBatchRunRepository = eodBatchRunRepository;
    }

    @Transactional
    public ReconciliationResult reconcile(LocalDate targetDate, EodBatchRun batchRun) {
        LocalDateTime startDateTime = targetDate.atStartOfDay();
        LocalDateTime endDateTime = targetDate.plusDays(1).atStartOfDay();

        long executionCount = countExecutions(startDateTime, endDateTime);
        long ledgerExecutionTransactionCount = countLedgerExecutionTransactions(startDateTime, endDateTime);
        long executionAmount = sumExecutionAmount(startDateTime, endDateTime);
        long ledgerExecutionTransactionAmount = sumLedgerExecutionTransactionAmount(startDateTime, endDateTime);

        List<ReconciliationBreak> breaks = new ArrayList<>();
        LocalDateTime detectedAt = LocalDateTime.now();

        if (executionCount != ledgerExecutionTransactionCount) {
            breaks.add(ReconciliationBreak.unresolved(
                    batchRun,
                    targetDate,
                    ReconciliationBreakType.EXECUTION_COUNT_MISMATCH,
                    "Execution count does not match ledger execution transaction count.",
                    String.valueOf(executionCount),
                    String.valueOf(ledgerExecutionTransactionCount),
                    detectedAt
            ));
        }

        if (executionAmount != ledgerExecutionTransactionAmount) {
            breaks.add(ReconciliationBreak.unresolved(
                    batchRun,
                    targetDate,
                    ReconciliationBreakType.AMOUNT_MISMATCH,
                    "Execution amount does not match ledger execution transaction amount.",
                    String.valueOf(executionAmount),
                    String.valueOf(ledgerExecutionTransactionAmount),
                    detectedAt
            ));
        }

        reconciliationBreakRepository.saveAll(breaks);
        return breaks.isEmpty() ? ReconciliationResult.OK : ReconciliationResult.BREAK_FOUND;
    }

    @Transactional(readOnly = true)
    public ReconciliationResponse getReconciliation(LocalDate targetDate, ReconciliationBreakStatus status) {
        LocalDate resolvedTargetDate = targetDate == null ? LocalDate.now() : targetDate;
        List<ReconciliationBreak> breaks = findBreaks(resolvedTargetDate, status);

        if (breaks.isEmpty() && eodBatchRunRepository.findTopByTargetDateOrderByStartedAtDesc(resolvedTargetDate).isEmpty()) {
            throw new BusinessException(ErrorCode.RECONCILIATION_NOT_FOUND);
        }

        long unresolvedCount = breaks.stream()
                .filter(reconciliationBreak -> reconciliationBreak.getStatus() == ReconciliationBreakStatus.UNRESOLVED)
                .count();
        long resolvedCount = breaks.stream()
                .filter(reconciliationBreak -> reconciliationBreak.getStatus() == ReconciliationBreakStatus.RESOLVED)
                .count();

        return new ReconciliationResponse(
                resolvedTargetDate,
                breaks.size(),
                unresolvedCount,
                resolvedCount,
                breaks.stream()
                        .map(this::toResponse)
                        .toList()
        );
    }

    private List<ReconciliationBreak> findBreaks(LocalDate targetDate, ReconciliationBreakStatus status) {
        if (status == null) {
            return reconciliationBreakRepository.findByTargetDateOrderByDetectedAtDesc(targetDate);
        }
        return reconciliationBreakRepository.findByTargetDateAndStatusOrderByDetectedAtDesc(targetDate, status);
    }

    private long countExecutions(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        return queryLong("""
                select count(*)
                from executions
                where executed_at >= :startDateTime
                  and executed_at < :endDateTime
                """, startDateTime, endDateTime);
    }

    private long countLedgerExecutionTransactions(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        return queryLong("""
                select count(*)
                from account_transactions
                where reference_type = 'EXECUTION'
                  and created_at >= :startDateTime
                  and created_at < :endDateTime
                """, startDateTime, endDateTime);
    }

    private long sumExecutionAmount(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        return queryLong("""
                select coalesce(sum(executed_amount), 0)
                from executions
                where executed_at >= :startDateTime
                  and executed_at < :endDateTime
                """, startDateTime, endDateTime);
    }

    private long sumLedgerExecutionTransactionAmount(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        return queryLong("""
                select coalesce(sum(amount), 0)
                from account_transactions
                where reference_type = 'EXECUTION'
                  and created_at >= :startDateTime
                  and created_at < :endDateTime
                """, startDateTime, endDateTime);
    }

    private long queryLong(String sql, LocalDateTime startDateTime, LocalDateTime endDateTime) {
        Number result = (Number) entityManager.createNativeQuery(sql)
                .setParameter("startDateTime", startDateTime)
                .setParameter("endDateTime", endDateTime)
                .getSingleResult();
        return result.longValue();
    }

    private ReconciliationBreakResponse toResponse(ReconciliationBreak reconciliationBreak) {
        return new ReconciliationBreakResponse(
                reconciliationBreak.getId(),
                reconciliationBreak.getType(),
                reconciliationBreak.getDescription(),
                reconciliationBreak.getExpectedValue(),
                reconciliationBreak.getActualValue(),
                reconciliationBreak.getStatus(),
                reconciliationBreak.getDetectedAt(),
                reconciliationBreak.getResolvedAt()
        );
    }
}
