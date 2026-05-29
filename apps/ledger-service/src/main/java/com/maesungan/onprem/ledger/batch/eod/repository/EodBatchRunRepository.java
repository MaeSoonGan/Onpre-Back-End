package com.maesungan.onprem.ledger.batch.eod.repository;

import com.maesungan.onprem.ledger.batch.eod.entity.EodBatchRun;
import com.maesungan.onprem.ledger.batch.eod.entity.EodBatchStatus;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EodBatchRunRepository extends JpaRepository<EodBatchRun, Long> {

    boolean existsByTargetDateAndStatus(LocalDate targetDate, EodBatchStatus status);

    Optional<EodBatchRun> findTopByTargetDateOrderByStartedAtDesc(LocalDate targetDate);
}
