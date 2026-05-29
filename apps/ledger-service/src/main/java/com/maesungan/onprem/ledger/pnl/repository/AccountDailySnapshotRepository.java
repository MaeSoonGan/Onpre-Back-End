package com.maesungan.onprem.ledger.pnl.repository;

import com.maesungan.onprem.ledger.pnl.entity.AccountDailySnapshot;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountDailySnapshotRepository extends JpaRepository<AccountDailySnapshot, Long> {

    Optional<AccountDailySnapshot> findByAccountIdAndSnapshotDate(Long accountId, LocalDate snapshotDate);

    Optional<AccountDailySnapshot> findTopByAccountIdAndSnapshotDateLessThanOrderBySnapshotDateDesc(
            Long accountId,
            LocalDate snapshotDate
    );

    Optional<AccountDailySnapshot> findTopByAccountIdAndSnapshotDateLessThanOrderBySnapshotDateAsc(
            Long accountId,
            LocalDate snapshotDate
    );

    @Query("""
            select snapshot
            from AccountDailySnapshot snapshot
            where snapshot.accountId = :accountId
              and (:startDate is null or snapshot.snapshotDate >= :startDate)
              and (:endDate is null or snapshot.snapshotDate <= :endDate)
            order by snapshot.snapshotDate asc
            """)
    List<AccountDailySnapshot> findSnapshots(
            @Param("accountId") Long accountId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
