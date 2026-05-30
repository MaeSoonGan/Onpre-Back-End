package com.maesungan.onprem.ledger.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
public class OrderEntity {

    @Id
    @Column(name = "id")
    private Long id;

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

    @Enumerated(EnumType.STRING)
    @Column(name = "price_type", nullable = false)
    private OrderPriceType priceType;

    @Column(name = "order_price")
    private Long orderPrice;

    @Column(name = "order_quantity", nullable = false)
    private Long orderQuantity;

    @Column(name = "executed_quantity", nullable = false)
    private Long executedQuantity;

    @Column(name = "canceled_quantity", nullable = false)
    private Long canceledQuantity;

    @Column(name = "remaining_quantity", nullable = false)
    private Long remainingQuantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private LedgerOrderStatus status;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected OrderEntity() {
    }

    public void reflectExecution(Long remainingQuantityAfter, LedgerOrderStatus statusAfter, LocalDateTime executedAt) {
        this.remainingQuantity = remainingQuantityAfter;
        this.executedQuantity = Math.max(0L, this.orderQuantity - this.canceledQuantity - remainingQuantityAfter);
        this.status = statusAfter;
        this.updatedAt = executedAt;
    }

    public Long getId() {
        return id;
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

    public OrderSide getSide() {
        return side;
    }

    public OrderPriceType getPriceType() {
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

    public LedgerOrderStatus getStatus() {
        return status;
    }
}
