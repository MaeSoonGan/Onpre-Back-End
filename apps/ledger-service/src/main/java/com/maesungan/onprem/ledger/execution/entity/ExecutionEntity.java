package com.maesungan.onprem.ledger.execution.entity;

import com.maesungan.onprem.ledger.order.entity.LedgerOrderStatus;
import com.maesungan.onprem.ledger.order.entity.OrderSide;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "executions")
public class ExecutionEntity {

    @Id
    @Column(name = "id")
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "contest_id", nullable = false)
    private Long contestId;

    @Column(name = "stock_id", nullable = false)
    private Long stockId;

    @Column(name = "stock_code", nullable = false)
    private String stockCode;

    @Column(name = "stock_name", nullable = false)
    private String stockName;

    @Enumerated(EnumType.STRING)
    @Column(name = "side", nullable = false)
    private OrderSide side;

    @Column(name = "executed_price", nullable = false)
    private Long executedPrice;

    @Column(name = "executed_quantity", nullable = false)
    private Long executedQuantity;

    @Column(name = "executed_amount", nullable = false)
    private Long executedAmount;

    @Column(name = "remaining_quantity_after", nullable = false)
    private Long remainingQuantityAfter;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_status_after", nullable = false)
    private LedgerOrderStatus orderStatusAfter;

    @Column(name = "executed_at", nullable = false)
    private LocalDateTime executedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected ExecutionEntity() {
    }

    public static ExecutionEntity from(
            Long executionId,
            Long orderId,
            Long accountId,
            Long memberId,
            Long contestId,
            Long stockId,
            String stockCode,
            String stockName,
            OrderSide side,
            Long executedPrice,
            Long executedQuantity,
            Long executedAmount,
            Long remainingQuantityAfter,
            LedgerOrderStatus orderStatusAfter,
            LocalDateTime executedAt
    ) {
        ExecutionEntity execution = new ExecutionEntity();
        execution.id = executionId;
        execution.orderId = orderId;
        execution.accountId = accountId;
        execution.memberId = memberId;
        execution.contestId = contestId;
        execution.stockId = stockId;
        execution.stockCode = stockCode;
        execution.stockName = stockName;
        execution.side = side;
        execution.executedPrice = executedPrice;
        execution.executedQuantity = executedQuantity;
        execution.executedAmount = executedAmount;
        execution.remainingQuantityAfter = remainingQuantityAfter;
        execution.orderStatusAfter = orderStatusAfter;
        execution.executedAt = executedAt;
        execution.createdAt = LocalDateTime.now();
        return execution;
    }
}
