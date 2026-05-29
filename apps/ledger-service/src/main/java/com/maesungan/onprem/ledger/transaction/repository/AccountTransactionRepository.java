package com.maesungan.onprem.ledger.transaction.repository;

import com.maesungan.onprem.ledger.transaction.entity.AccountTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountTransactionRepository extends JpaRepository<AccountTransaction, Long> {
}
