package com.maesungan.onprem.execution.order.repository;

import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderStatus;
import com.maesungan.onprem.execution.order.domain.OrderType;
import com.maesungan.onprem.execution.order.domain.PriceType;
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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select o
            from OrderEntity o
            where o.status in :statuses
              and o.remainingQuantity > 0
            order by o.stockCode asc, o.orderedAt asc, o.orderId asc
            """)
    List<OrderEntity> findPendingOrdersForUpdate(@Param("statuses") Collection<OrderStatus> statuses);

    @Query("""
            select distinct o.stockCode
            from OrderEntity o
            where o.status in :statuses
              and o.priceType = :priceType
              and o.remainingQuantity > 0
            order by o.stockCode asc
            """)
    List<String> findPendingLimitStockCodes(
            @Param("statuses") Collection<OrderStatus> statuses,
            @Param("priceType") PriceType priceType
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select o
            from OrderEntity o
            where o.stockCode = :stockCode
              and o.status in :statuses
              and o.priceType = :priceType
              and o.orderType = :orderType
              and o.remainingQuantity > 0
              and o.orderPrice >= :currentPrice
            order by o.orderPrice desc, o.orderedAt asc, o.orderId asc
            """)
    List<OrderEntity> findExecutableBuyLimitOrdersForUpdate(
            @Param("stockCode") String stockCode,
            @Param("currentPrice") Long currentPrice,
            @Param("statuses") Collection<OrderStatus> statuses,
            @Param("priceType") PriceType priceType,
            @Param("orderType") OrderType orderType
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select o
            from OrderEntity o
            where o.stockCode = :stockCode
              and o.status in :statuses
              and o.priceType = :priceType
              and o.orderType = :orderType
              and o.remainingQuantity > 0
              and o.orderPrice <= :currentPrice
            order by o.orderPrice asc, o.orderedAt asc, o.orderId asc
            """)
    List<OrderEntity> findExecutableSellLimitOrdersForUpdate(
            @Param("stockCode") String stockCode,
            @Param("currentPrice") Long currentPrice,
            @Param("statuses") Collection<OrderStatus> statuses,
            @Param("priceType") PriceType priceType,
            @Param("orderType") OrderType orderType
    );

    default List<OrderEntity> findPendingOrdersByAccountId(Long accountId) {
        return findPendingOrdersByAccountId(accountId, OrderStatus.pendingStatuses());
    }

    default List<OrderEntity> findPendingOrdersForUpdate() {
        return findPendingOrdersForUpdate(OrderStatus.pendingStatuses());
    }

    default List<String> findPendingLimitStockCodes() {
        return findPendingLimitStockCodes(OrderStatus.pendingStatuses(), PriceType.LIMIT);
    }

    default List<OrderEntity> findExecutableBuyLimitOrdersForUpdate(String stockCode, Long currentPrice) {
        return findExecutableBuyLimitOrdersForUpdate(
                stockCode,
                currentPrice,
                OrderStatus.pendingStatuses(),
                PriceType.LIMIT,
                OrderType.BUY
        );
    }

    default List<OrderEntity> findExecutableSellLimitOrdersForUpdate(String stockCode, Long currentPrice) {
        return findExecutableSellLimitOrdersForUpdate(
                stockCode,
                currentPrice,
                OrderStatus.pendingStatuses(),
                PriceType.LIMIT,
                OrderType.SELL
        );
    }
}
