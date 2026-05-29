package com.maesungan.onprem.execution.order.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "orders",
        indexes = {
                @Index(name = "idx_orders_account_status", columnList = "account_id,status"),
                @Index(name = "idx_orders_account_ordered_at", columnList = "account_id,ordered_at")
        }
)
public class OrderEntity {

    @Id
    @Column(name = "id", nullable = false)
    private Long orderId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "stock_code", nullable = false, length = 20)
    private String stockCode;

    @Column(name = "stock_name", nullable = false, length = 100)
    private String stockName;

    @Enumerated(EnumType.STRING)
    @Column(name = "side", nullable = false, length = 10)
    private OrderType orderType;

    @Enumerated(EnumType.STRING)
    @Column(name = "price_type", nullable = false, length = 10)
    private PriceType priceType;

    @Column(name = "order_price")
    private Long orderPrice;

    @Column(name = "order_quantity", nullable = false)
    private Long orderQuantity;

    @Column(name = "executed_quantity", nullable = false)
    private Long executedQuantity;

    @Column(name = "remaining_quantity", nullable = false)
    private Long remainingQuantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OrderStatus status;

    @Column(name = "ordered_at", nullable = false)
    private LocalDateTime orderedAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected OrderEntity() {
    }

    public OrderEntity(
            Long orderId,
            Long accountId,
            String stockCode,
            String stockName,
            OrderType orderType,
            PriceType priceType,
            Long orderPrice,
            Long orderQuantity,
            Long executedQuantity,
            Long remainingQuantity,
            OrderStatus status,
            LocalDateTime orderedAt,
            LocalDateTime updatedAt
    ) {
        this.orderId = orderId;
        this.accountId = accountId;
        this.stockCode = stockCode;
        this.stockName = stockName;
        this.orderType = orderType;
        this.priceType = priceType;
        this.orderPrice = orderPrice;
        this.orderQuantity = orderQuantity;
        this.executedQuantity = executedQuantity;
        this.remainingQuantity = remainingQuantity;
        this.status = status;
        this.orderedAt = orderedAt;
        this.updatedAt = updatedAt;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getAccountId() {
        return accountId;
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

    public PriceType getPriceType() {
        return priceType;
    }

    public Long getOrderPrice() {
        return orderPrice;
    }

    public Long getOrderQuantity() {
        return orderQuantity;
    }

    public Long getExecutedQuantity() {
        return executedQuantity;
    }

    public Long getRemainingQuantity() {
        return remainingQuantity;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public LocalDateTime getOrderedAt() {
        return orderedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
