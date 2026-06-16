package com.maesungan.onprem.ledger.batch.eod.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "eod_batch_runs")
public class EodBatchRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "target_date", nullable = false)
    private LocalDate targetDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private EodBatchStatus status;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "snapshot_count")
    private Long snapshotCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "reconciliation_result", nullable = false)
    private ReconciliationResult reconciliationResult;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected EodBatchRun() {
    }

    public static EodBatchRun start(LocalDate targetDate, LocalDateTime startedAt) {
        EodBatchRun batchRun = new EodBatchRun();
        batchRun.targetDate = targetDate;
        batchRun.status = EodBatchStatus.RUNNING;
        batchRun.startedAt = startedAt;
        batchRun.reconciliationResult = ReconciliationResult.NOT_RUN;
        batchRun.createdAt = startedAt;
        return batchRun;
    }

    public void complete(Long snapshotCount, ReconciliationResult reconciliationResult, LocalDateTime completedAt) {
        this.status = EodBatchStatus.COMPLETED;
        this.snapshotCount = snapshotCount;
        this.reconciliationResult = reconciliationResult;
        this.completedAt = completedAt;
    }

    public void fail(String errorMessage, LocalDateTime completedAt) {
        this.status = EodBatchStatus.FAILED;
        this.errorMessage = errorMessage;
        this.completedAt = completedAt;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getTargetDate() {
        return targetDate;
    }

    public EodBatchStatus getStatus() {
        return status;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public Long getSnapshotCount() {
        return snapshotCount;
    }

    public ReconciliationResult getReconciliationResult() {
        return reconciliationResult;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
