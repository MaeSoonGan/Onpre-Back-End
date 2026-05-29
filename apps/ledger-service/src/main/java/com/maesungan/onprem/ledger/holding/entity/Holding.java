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
