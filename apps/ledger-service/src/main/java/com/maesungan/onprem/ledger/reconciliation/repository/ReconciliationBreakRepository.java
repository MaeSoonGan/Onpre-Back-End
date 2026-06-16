package com.maesungan.onprem.ledger.reconciliation.repository;

import com.maesungan.onprem.ledger.reconciliation.entity.ReconciliationBreak;
import com.maesungan.onprem.ledger.reconciliation.entity.ReconciliationBreakStatus;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReconciliationBreakRepository extends JpaRepository<ReconciliationBreak, Long> {

    List<ReconciliationBreak> findByTargetDateOrderByDetectedAtDesc(LocalDate targetDate);

    List<ReconciliationBreak> findByTargetDateAndStatusOrderByDetectedAtDesc(
            LocalDate targetDate,
            ReconciliationBreakStatus status
    );
}
