package com.maesungan.onprem.ledger.reconciliation.entity;

import com.maesungan.onprem.ledger.batch.eod.entity.EodBatchRun;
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
@Table(name = "reconciliation_breaks")
public class ReconciliationBreak {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "target_date", nullable = false)
    private LocalDate targetDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private ReconciliationBreakType type;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "expected_value", nullable = false)
    private String expectedValue;

    @Column(name = "actual_value", nullable = false)
    private String actualValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ReconciliationBreakStatus status;

    @Column(name = "detected_at", nullable = false)
    private LocalDateTime detectedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "resolution_note")
    private String resolutionNote;

    protected ReconciliationBreak() {
    }

    public static ReconciliationBreak unresolved(
            EodBatchRun batchRun,
            LocalDate targetDate,
            ReconciliationBreakType type,
            String description,
            String expectedValue,
            String actualValue,
            LocalDateTime detectedAt
    ) {
        ReconciliationBreak reconciliationBreak = new ReconciliationBreak();
        reconciliationBreak.batchId = batchRun.getId();
        reconciliationBreak.targetDate = targetDate;
        reconciliationBreak.type = type;
        reconciliationBreak.description = description;
        reconciliationBreak.expectedValue = expectedValue;
        reconciliationBreak.actualValue = actualValue;
        reconciliationBreak.status = ReconciliationBreakStatus.UNRESOLVED;
        reconciliationBreak.detectedAt = detectedAt;
        return reconciliationBreak;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getTargetDate() {
        return targetDate;
    }

    public ReconciliationBreakType getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public String getExpectedValue() {
        return expectedValue;
    }

    public String getActualValue() {
        return actualValue;
    }

    public ReconciliationBreakStatus getStatus() {
        return status;
    }

    public LocalDateTime getDetectedAt() {
        return detectedAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }
}
