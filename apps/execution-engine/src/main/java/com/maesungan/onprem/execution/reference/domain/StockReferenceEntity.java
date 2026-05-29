package com.maesungan.onprem.execution.reference.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "stocks")
public class StockReferenceEntity {

    @Id
    @Column(name = "id", nullable = false)
    private Long stockId;

    @Column(name = "stock_code", nullable = false, length = 20)
    private String stockCode;

    protected StockReferenceEntity() {
    }

    public StockReferenceEntity(Long stockId, String stockCode) {
        this.stockId = stockId;
        this.stockCode = stockCode;
    }

    public Long getStockId() {
        return stockId;
    }

    public String getStockCode() {
        return stockCode;
    }
}
