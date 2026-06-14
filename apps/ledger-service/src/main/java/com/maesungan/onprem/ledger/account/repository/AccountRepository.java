package com.maesungan.onprem.ledger.account.repository;

import com.maesungan.onprem.ledger.account.entity.Account;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByMemberIdAndContestId(Long memberId, Long contestId);

    boolean existsByMemberIdAndContestId(Long memberId, Long contestId);
}
