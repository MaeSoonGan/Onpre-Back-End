package com.maesungan.onprem.ledger.transaction.repository;

import com.maesungan.onprem.ledger.transaction.entity.AccountTransaction;
import com.maesungan.onprem.ledger.transaction.entity.ReferenceType;
import com.maesungan.onprem.ledger.transaction.entity.TransactionType;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountTransactionRepository extends JpaRepository<AccountTransaction, Long> {

    boolean existsByReferenceTypeAndReferenceId(ReferenceType referenceType, Long referenceId);

    List<AccountTransaction> findByAccountIdAndStockCodeAndTypeOrderByCreatedAtDesc(
            Long accountId,
            String stockCode,
            TransactionType type
    );

    @Query("""
            select transaction
            from AccountTransaction transaction
            where transaction.accountId = :accountId
              and (:startDateTime is null or transaction.createdAt >= :startDateTime)
              and (:endDateTime is null or transaction.createdAt < :endDateTime)
              and (:stockCode is null or transaction.stockCode = :stockCode)
              and (:type is null or transaction.type = :type)
            order by transaction.createdAt desc, transaction.id desc
            """)
    Page<AccountTransaction> findTransactions(
            @Param("accountId") Long accountId,
            @Param("startDateTime") LocalDateTime startDateTime,
            @Param("endDateTime") LocalDateTime endDateTime,
            @Param("stockCode") String stockCode,
            @Param("type") TransactionType type,
            Pageable pageable
    );
}
