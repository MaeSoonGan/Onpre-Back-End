package com.maesungan.onprem.execution.reference.repository;

import com.maesungan.onprem.execution.reference.domain.StockReferenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StockReferenceRepository extends JpaRepository<StockReferenceEntity, Long> {

    Optional<StockReferenceEntity> findByStockCode(String stockCode);
}
