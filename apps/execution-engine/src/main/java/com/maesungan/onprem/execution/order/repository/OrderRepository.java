package com.maesungan.onprem.execution.order.repository;

import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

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

    default List<OrderEntity> findPendingOrdersByAccountId(Long accountId) {
        return findPendingOrdersByAccountId(accountId, OrderStatus.pendingStatuses());
    }
}
