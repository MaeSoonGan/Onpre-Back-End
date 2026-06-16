package com.maesungan.onprem.ledger.order.repository;

import com.maesungan.onprem.ledger.order.entity.OrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, Long> {
}
