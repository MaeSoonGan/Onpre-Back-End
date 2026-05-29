package com.maesungan.onprem.ledger.account.repository;

import com.maesungan.onprem.ledger.account.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {
}
