package com.maesungan.onprem.execution.execution.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
    @Column(name = "id", nullable = false)
    private Long executionId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "executed_price", nullable = false)
    private Long executedPrice;

    @Column(name = "executed_quantity", nullable = false)
    private Long executedQuantity;

    @Column(name = "executed_amount", nullable = false)
    private Long executedAmount;

    @Column(name = "executed_at", nullable = false)
    private LocalDateTime executedAt;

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
        this.executionId = executionId;
        this.orderId = orderId;
        this.executedPrice = executedPrice;
        this.executedQuantity = executedQuantity;
        this.executedAmount = executedAmount;
        this.executedAt = executedAt;
    }

    public Long getExecutionId() {
        return executionId;
    }

    public Long getOrderId() {
        return orderId;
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

    public LocalDateTime getExecutedAt() {
        return executedAt;
    }
}
