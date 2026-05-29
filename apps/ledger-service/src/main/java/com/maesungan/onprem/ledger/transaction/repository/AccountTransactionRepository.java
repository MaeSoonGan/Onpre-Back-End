package com.maesungan.onprem.ledger.transaction.repository;

import com.maesungan.onprem.ledger.transaction.entity.AccountTransaction;
import com.maesungan.onprem.ledger.transaction.entity.TransactionType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountTransactionRepository extends JpaRepository<AccountTransaction, Long> {

    List<AccountTransaction> findByAccountIdAndStockCodeAndTypeOrderByCreatedAtDesc(
            Long accountId,
            String stockCode,
            TransactionType type
    );
}
