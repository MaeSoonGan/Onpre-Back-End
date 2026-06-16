package com.maesungan.onprem.ledger.holding.repository;

import com.maesungan.onprem.ledger.holding.entity.Holding;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HoldingRepository extends JpaRepository<Holding, Long> {

    List<Holding> findByAccountIdAndQuantityGreaterThanOrderByStockCodeAsc(Long accountId, Long quantity);

    Optional<Holding> findByAccountIdAndStockCodeAndQuantityGreaterThan(
            Long accountId,
            String stockCode,
            Long quantity
    );

    Optional<Holding> findByAccountIdAndStockCode(Long accountId, String stockCode);
}
