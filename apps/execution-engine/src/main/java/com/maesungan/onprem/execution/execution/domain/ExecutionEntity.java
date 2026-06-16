package com.maesungan.onprem.execution.execution.domain;

import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderStatus;
import com.maesungan.onprem.execution.order.domain.OrderType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "executions",
        indexes = {
                @Index(name = "idx_executions_order_id", columnList = "order_id")
        }
)
public class ExecutionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long executionId;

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

    @Column(name = "stock_code", nullable = false, length = 20)
    private String stockCode;

    @Column(name = "stock_name", nullable = false, length = 100)
    private String stockName;

    @Enumerated(EnumType.STRING)
    @Column(name = "side", nullable = false, length = 10)
    private OrderType orderType;

    @Column(name = "executed_price", nullable = false)
    private Long executedPrice;

    @Column(name = "executed_quantity", nullable = false)
    private Long executedQuantity;

    @Column(name = "executed_amount", nullable = false)
    private Long executedAmount;

    @Column(name = "remaining_quantity_after", nullable = false)
    private Long remainingQuantityAfter;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_status_after", nullable = false, length = 20)
    private OrderStatus orderStatusAfter;

    @Column(name = "executed_at", nullable = false)
    private LocalDateTime executedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected ExecutionEntity() {
    }

    public ExecutionEntity(
            Long executionId,
            Long orderId,
            Long executedPrice,
            Long executedQuantity,
            Long executedAmount,
            LocalDateTime executedAt
    ) {
        this(
                executionId,
                orderId,
                0L,
                0L,
                0L,
                0L,
                "",
                "",
                OrderType.BUY,
                executedPrice,
                executedQuantity,
                executedAmount,
                0L,
                OrderStatus.FILLED,
                executedAt,
                executedAt
        );
    }

    public ExecutionEntity(
            Long executionId,
            Long orderId,
            Long accountId,
            Long memberId,
            Long contestId,
            Long stockId,
            String stockCode,
            String stockName,
            OrderType orderType,
            Long executedPrice,
            Long executedQuantity,
            Long executedAmount,
            Long remainingQuantityAfter,
            OrderStatus orderStatusAfter,
            LocalDateTime executedAt,
            LocalDateTime createdAt
    ) {
        this.executionId = executionId;
        this.orderId = orderId;
        this.accountId = accountId;
        this.memberId = memberId;
        this.contestId = contestId;
        this.stockId = stockId;
        this.stockCode = stockCode;
        this.stockName = stockName;
        this.orderType = orderType;
        this.executedPrice = executedPrice;
        this.executedQuantity = executedQuantity;
        this.executedAmount = executedAmount;
        this.remainingQuantityAfter = remainingQuantityAfter;
        this.orderStatusAfter = orderStatusAfter;
        this.executedAt = executedAt;
        this.createdAt = createdAt;
    }

    public static ExecutionEntity fromExecutedOrder(
            OrderEntity order,
            Long executedPrice,
            Long executedQuantity,
            LocalDateTime executedAt
    ) {
        return new ExecutionEntity(
                null,
                order.getOrderId(),
                order.getAccountId(),
                order.getMemberId(),
                order.getContestId(),
                order.getStockId(),
                order.getStockCode(),
                order.getStockName(),
                order.getOrderType(),
                executedPrice,
                executedQuantity,
                executedPrice * executedQuantity,
                order.getRemainingQuantity(),
                order.getStatus(),
                executedAt,
                executedAt
        );
    }

    public Long getExecutionId() {
        return executionId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getAccountId() {
        return accountId;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getContestId() {
        return contestId;
    }

    public Long getStockId() {
        return stockId;
    }

    public String getStockCode() {
        return stockCode;
    }

    public String getStockName() {
        return stockName;
    }

    public OrderType getOrderType() {
        return orderType;
    }

    public Long getExecutedPrice() {
        return executedPrice;
    }

    public Long getExecutedQuantity() {
        return executedQuantity;
    }

    public Long getExecutedAmount() {
        return executedAmount;
    }

    public Long getRemainingQuantityAfter() {
        return remainingQuantityAfter;
    }

    public OrderStatus getOrderStatusAfter() {
        return orderStatusAfter;
    }

    public LocalDateTime getExecutedAt() {
        return executedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
