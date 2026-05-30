package com.maesungan.onprem.ledger.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "order_status_histories")
public class OrderStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false)
    private OrderStatusChangeType changeType;

    @Column(name = "before_status")
    private String beforeStatus;

    @Column(name = "after_status", nullable = false)
    private String afterStatus;

    @Column(name = "before_remaining_quantity")
    private Long beforeRemainingQuantity;

    @Column(name = "after_remaining_quantity")
    private Long afterRemainingQuantity;

    @Column(name = "reason")
    private String reason;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;

    protected OrderStatusHistory() {
    }

    public static OrderStatusHistory execution(
            OrderEntity order,
            LedgerOrderStatus beforeStatus,
            Long beforeRemainingQuantity,
            LocalDateTime changedAt
    ) {
        OrderStatusHistory history = new OrderStatusHistory();
        history.orderId = order.getId();
        history.changeType = order.getStatus() == LedgerOrderStatus.FILLED
                ? OrderStatusChangeType.FILL
                : OrderStatusChangeType.PARTIAL_FILL;
        history.beforeStatus = beforeStatus.name();
        history.afterStatus = order.getStatus().name();
        history.beforeRemainingQuantity = beforeRemainingQuantity;
        history.afterRemainingQuantity = order.getRemainingQuantity();
        history.reason = "Execution result reflected.";
        history.changedAt = changedAt;
        return history;
    }
}
