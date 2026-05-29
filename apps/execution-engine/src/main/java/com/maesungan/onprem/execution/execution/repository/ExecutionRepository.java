package com.maesungan.onprem.execution.execution.repository;

import com.maesungan.onprem.execution.execution.domain.ExecutionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExecutionRepository extends JpaRepository<ExecutionEntity, Long> {

    List<ExecutionEntity> findByOrderIdOrderByExecutedAtAsc(Long orderId);
}
