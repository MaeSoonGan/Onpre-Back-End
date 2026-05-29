package com.maesungan.onprem.execution.order.repository;

import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    @Query("""
            select o
            from OrderEntity o
            where o.accountId = :accountId
              and o.status in :statuses
              and o.remainingQuantity > 0
            order by o.orderedAt desc
            """)
    List<OrderEntity> findPendingOrdersByAccountId(
            @Param("accountId") Long accountId,
            @Param("statuses") Collection<OrderStatus> statuses
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select o
            from OrderEntity o
            where o.orderId = :orderId
              and o.accountId = :accountId
            """)
    Optional<OrderEntity> findByOrderIdAndAccountIdForUpdate(
            @Param("orderId") Long orderId,
            @Param("accountId") Long accountId
    );

    default List<OrderEntity> findPendingOrdersByAccountId(Long accountId) {
        return findPendingOrdersByAccountId(accountId, OrderStatus.pendingStatuses());
    }
}
