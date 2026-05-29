package com.maesungan.onprem.ledger.account.repository;

import com.maesungan.onprem.ledger.account.entity.AccountBalance;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountBalanceRepository extends JpaRepository<AccountBalance, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select accountBalance from AccountBalance accountBalance where accountBalance.accountId = :accountId")
    Optional<AccountBalance> findByAccountIdForUpdate(@Param("accountId") Long accountId);
}
