package com.maesungan.onprem.execution.reference.repository;

import com.maesungan.onprem.execution.reference.domain.AccountReferenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountReferenceRepository extends JpaRepository<AccountReferenceEntity, Long> {
}
