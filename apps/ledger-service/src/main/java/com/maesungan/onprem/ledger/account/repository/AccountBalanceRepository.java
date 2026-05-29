package com.maesungan.onprem.ledger.account.repository;

import com.maesungan.onprem.ledger.account.entity.AccountBalance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountBalanceRepository extends JpaRepository<AccountBalance, Long> {
}
