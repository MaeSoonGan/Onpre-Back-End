package com.maesungan.onprem.ledger.execution.repository;

import com.maesungan.onprem.ledger.execution.entity.ExecutionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExecutionRepository extends JpaRepository<ExecutionEntity, Long> {
}
