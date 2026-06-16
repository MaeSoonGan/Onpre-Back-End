package com.maesungan.onprem.ledger.order.repository;

import com.maesungan.onprem.ledger.order.entity.OrderEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select orderEntity from OrderEntity orderEntity where orderEntity.id = :orderId")
    Optional<OrderEntity> findByIdForUpdate(@Param("orderId") Long orderId);
}
