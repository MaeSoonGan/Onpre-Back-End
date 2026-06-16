package com.maesungan.onprem.ledger.holding.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "holdings")
public class Holding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "stock_id", nullable = false)
    private Long stockId;

    @Column(name = "stock_code", nullable = false)
    private String stockCode;

    @Column(name = "stock_name", nullable = false)
    private String stockName;

    @Column(name = "quantity", nullable = false)
    private Long quantity;

    @Column(name = "available_quantity", nullable = false)
    private Long availableQuantity;

    @Column(name = "average_price", nullable = false)
    private Long averagePrice;

    @Column(name = "total_buy_amount", nullable = false)
    private Long totalBuyAmount;

    @Column(name = "realized_pnl", nullable = false)
    private Long realizedPnl;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Holding() {
    }

    public static Holding buy(
            Long accountId,
            Long stockId,
            String stockCode,
            String stockName,
            Long executedPrice,
            Long executedQuantity,
            LocalDateTime processedAt
    ) {
        Holding holding = new Holding();
        holding.accountId = accountId;
        holding.stockId = stockId;
        holding.stockCode = stockCode;
        holding.stockName = stockName;
        holding.quantity = executedQuantity;
        holding.availableQuantity = executedQuantity;
        holding.averagePrice = executedPrice;
        holding.totalBuyAmount = executedPrice * executedQuantity;
        holding.realizedPnl = 0L;
        holding.updatedAt = processedAt;
        return holding;
    }

    public void applyBuy(Long executedPrice, Long executedQuantity, LocalDateTime processedAt) {
        Long buyAmount = executedPrice * executedQuantity;
        Long newQuantity = this.quantity + executedQuantity;
        Long newTotalBuyAmount = this.totalBuyAmount + buyAmount;

        this.quantity = newQuantity;
        this.availableQuantity += executedQuantity;
        this.totalBuyAmount = newTotalBuyAmount;
        this.averagePrice = newQuantity == 0 ? 0L : newTotalBuyAmount / newQuantity;
        this.updatedAt = processedAt;
    }

    public Long applySell(Long executedPrice, Long executedQuantity, LocalDateTime processedAt) {
        if (executedQuantity > this.quantity) {
            throw new IllegalArgumentException("executedQuantity must not exceed holding quantity.");
        }

        Long costBasisAmount = this.averagePrice * executedQuantity;
        Long realizedPnlAmount = (executedPrice - this.averagePrice) * executedQuantity;

        this.quantity -= executedQuantity;
        this.availableQuantity = Math.max(0L, this.availableQuantity - executedQuantity);
        this.totalBuyAmount = Math.max(0L, this.totalBuyAmount - costBasisAmount);
        if (this.quantity == 0L) {
            this.averagePrice = 0L;
            this.totalBuyAmount = 0L;
        }
        this.realizedPnl += realizedPnlAmount;
        this.updatedAt = processedAt;
        return realizedPnlAmount;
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

    public Long getQuantity() {
        return quantity;
    }

    public Long getStockId() {
        return stockId;
    }

    public Long getAveragePrice() {
        return averagePrice;
    }

    public Long getTotalBuyAmount() {
        return totalBuyAmount;
    }

    public Long getRealizedPnl() {
        return realizedPnl;
    }
}
