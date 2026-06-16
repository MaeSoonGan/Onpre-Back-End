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

    @Column(name = "order_request_id", length = 100)
    private String orderRequestId;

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

    @Enumerated(EnumType.STRING)
    @Column(name = "price_type", nullable = false, length = 10)
    private PriceType priceType;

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
    @Column(name = "status", nullable = false, length = 20)
    private OrderStatus status;

    @Column(name = "reject_reason")
    private String rejectReason;

    @Column(name = "ordered_at", nullable = false)
    private LocalDateTime orderedAt;

    @Column(name = "accepted_at")
    private LocalDateTime acceptedAt;

    @Column(name = "canceled_at")
    private LocalDateTime canceledAt;

    @Column(name = "expired_at")
    private LocalDateTime expiredAt;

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
        this(
                orderId,
                null,
                accountId,
                0L,
                0L,
                0L,
                stockCode,
                stockName,
                orderType,
                priceType,
                orderPrice,
                orderQuantity,
                executedQuantity,
                0L,
                remainingQuantity,
                status,
                null,
                orderedAt,
                orderedAt,
                null,
                null,
                updatedAt
        );
    }

    public OrderEntity(
            Long orderId,
            String orderRequestId,
            Long accountId,
            Long memberId,
            Long contestId,
            Long stockId,
            String stockCode,
            String stockName,
            OrderType orderType,
            PriceType priceType,
            Long orderPrice,
            Long orderQuantity,
            Long executedQuantity,
            Long canceledQuantity,
            Long remainingQuantity,
            OrderStatus status,
            String rejectReason,
            LocalDateTime orderedAt,
            LocalDateTime acceptedAt,
            LocalDateTime canceledAt,
            LocalDateTime expiredAt,
            LocalDateTime updatedAt
    ) {
        this.orderId = orderId;
        this.orderRequestId = orderRequestId;
        this.accountId = accountId;
        this.memberId = memberId;
        this.contestId = contestId;
        this.stockId = stockId;
        this.stockCode = stockCode;
        this.stockName = stockName;
        this.orderType = orderType;
        this.priceType = priceType;
        this.orderPrice = orderPrice;
        this.orderQuantity = orderQuantity;
        this.executedQuantity = executedQuantity;
        this.canceledQuantity = canceledQuantity;
        this.remainingQuantity = remainingQuantity;
        this.status = status;
        this.rejectReason = rejectReason;
        this.orderedAt = orderedAt;
        this.acceptedAt = acceptedAt;
        this.canceledAt = canceledAt;
        this.expiredAt = expiredAt;
        this.updatedAt = updatedAt;
    }

    public static OrderEntity accept(
            Long orderId,
            Long accountId,
            Long memberId,
            Long contestId,
            Long stockId,
            String stockCode,
            String stockName,
            OrderType orderType,
            PriceType priceType,
            Long orderPrice,
            Long orderQuantity,
            LocalDateTime requestedAt
    ) {
        return new OrderEntity(
                orderId,
                null,
                accountId,
                memberId,
                contestId,
                stockId,
                stockCode,
                stockName,
                orderType,
                priceType,
                orderPrice,
                orderQuantity,
                0L,
                0L,
                orderQuantity,
                OrderStatus.ACCEPTED,
                null,
                requestedAt,
                requestedAt,
                null,
                null,
                requestedAt
        );
    }

    public void modify(Long newPrice, Long newQuantity, LocalDateTime requestedAt) {
        validatePendingOrder("modify");

        if (newPrice != null) {
            this.orderPrice = newPrice;
        }

        if (newQuantity != null) {
            modifyQuantity(newQuantity);
        }

        this.updatedAt = requestedAt;
    }

    public void cancel(LocalDateTime requestedAt) {
        validatePendingOrder("cancel");

        this.canceledQuantity += this.remainingQuantity;
        this.remainingQuantity = 0L;
        this.status = this.executedQuantity > 0 ? OrderStatus.PARTIALLY_CANCELED : OrderStatus.CANCELED;
        this.canceledAt = requestedAt;
        this.updatedAt = requestedAt;
    }

    public void execute(Long executionQuantity, LocalDateTime executedAt) {
        validatePendingOrder("execute");
        if (executionQuantity == null || executionQuantity <= 0) {
            throw new IllegalArgumentException("executionQuantity must be positive.");
        }
        if (executionQuantity > this.remainingQuantity) {
            throw new IllegalArgumentException("executionQuantity must not exceed remainingQuantity.");
        }

        this.executedQuantity += executionQuantity;
        this.remainingQuantity -= executionQuantity;
        this.status = this.remainingQuantity == 0L ? OrderStatus.FILLED : OrderStatus.PARTIALLY_FILLED;
        this.updatedAt = executedAt;
    }

    public void reject(String rejectReason, LocalDateTime rejectedAt) {
        if (this.status.isTerminal()) {
            throw new IllegalStateException("Cannot reject terminal order. orderId=" + this.orderId);
        }
        if (this.executedQuantity > 0) {
            throw new IllegalStateException("Cannot reject executed order. orderId=" + this.orderId);
        }

        this.remainingQuantity = 0L;
        this.status = OrderStatus.REJECTED;
        this.rejectReason = rejectReason;
        this.updatedAt = rejectedAt;
    }

    private void modifyQuantity(Long newQuantity) {
        if (newQuantity <= this.executedQuantity) {
            throw new IllegalArgumentException("newQuantity must be greater than executedQuantity.");
        }

        long newRemainingQuantity = newQuantity - this.executedQuantity - this.canceledQuantity;
        if (newRemainingQuantity <= 0) {
            throw new IllegalArgumentException("remainingQuantity must be positive after modify.");
        }

        this.orderQuantity = newQuantity;
        this.remainingQuantity = newRemainingQuantity;
    }

    private void validatePendingOrder(String action) {
        if (this.status.isTerminal()) {
            throw new IllegalStateException("Cannot " + action + " terminal order. orderId=" + this.orderId);
        }
        if (this.remainingQuantity <= 0) {
            throw new IllegalStateException("Cannot " + action + " order without remaining quantity. orderId=" + this.orderId);
        }
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getOrderRequestId() {
        return orderRequestId;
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

    public Long getCanceledQuantity() {
        return canceledQuantity;
    }

    public Long getRemainingQuantity() {
        return remainingQuantity;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public String getRejectReason() {
        return rejectReason;
    }

    public LocalDateTime getOrderedAt() {
        return orderedAt;
    }

    public LocalDateTime getAcceptedAt() {
        return acceptedAt;
    }

    public LocalDateTime getCanceledAt() {
        return canceledAt;
    }

    public LocalDateTime getExpiredAt() {
        return expiredAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
