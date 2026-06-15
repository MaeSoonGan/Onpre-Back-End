package com.maesungan.onprem.execution.reference.repository;

import com.maesungan.onprem.execution.reference.domain.AccountBalanceReferenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountBalanceReferenceRepository extends JpaRepository<AccountBalanceReferenceEntity, Long> {
}
