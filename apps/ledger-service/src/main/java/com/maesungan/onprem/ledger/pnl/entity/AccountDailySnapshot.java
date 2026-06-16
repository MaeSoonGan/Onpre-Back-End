package com.maesungan.onprem.ledger.pnl.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "account_daily_snapshots")
public class AccountDailySnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "snapshot_date", nullable = false)
    private LocalDate snapshotDate;

    @Column(name = "cash_balance", nullable = false)
    private Long cashBalance;

    @Column(name = "stock_evaluation_amount", nullable = false)
    private Long stockEvaluationAmount;

    @Column(name = "total_asset", nullable = false)
    private Long totalAsset;

    @Column(name = "realized_pnl", nullable = false)
    private Long realizedPnl;

    @Column(name = "unrealized_pnl", nullable = false)
    private Long unrealizedPnl;

    @Column(name = "daily_return_rate", nullable = false)
    private BigDecimal dailyReturnRate;

    @Column(name = "cumulative_return_rate", nullable = false)
    private BigDecimal cumulativeReturnRate;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected AccountDailySnapshot() {
    }

    public static AccountDailySnapshot create(
            Long accountId,
            LocalDate snapshotDate,
            Long cashBalance,
            Long stockEvaluationAmount,
            Long totalAsset,
            Long realizedPnl,
            Long unrealizedPnl,
            BigDecimal dailyReturnRate,
            BigDecimal cumulativeReturnRate,
            LocalDateTime createdAt
    ) {
        AccountDailySnapshot snapshot = new AccountDailySnapshot();
        snapshot.accountId = accountId;
        snapshot.snapshotDate = snapshotDate;
        snapshot.cashBalance = cashBalance;
        snapshot.stockEvaluationAmount = stockEvaluationAmount;
        snapshot.totalAsset = totalAsset;
        snapshot.realizedPnl = realizedPnl;
        snapshot.unrealizedPnl = unrealizedPnl;
        snapshot.dailyReturnRate = dailyReturnRate;
        snapshot.cumulativeReturnRate = cumulativeReturnRate;
        snapshot.createdAt = createdAt;
        return snapshot;
    }

    public void update(
            Long cashBalance,
            Long stockEvaluationAmount,
            Long totalAsset,
            Long realizedPnl,
            Long unrealizedPnl,
            BigDecimal dailyReturnRate,
            BigDecimal cumulativeReturnRate
    ) {
        this.cashBalance = cashBalance;
        this.stockEvaluationAmount = stockEvaluationAmount;
        this.totalAsset = totalAsset;
        this.realizedPnl = realizedPnl;
        this.unrealizedPnl = unrealizedPnl;
        this.dailyReturnRate = dailyReturnRate;
        this.cumulativeReturnRate = cumulativeReturnRate;
    }

    public LocalDate getSnapshotDate() {
        return snapshotDate;
    }

    public Long getTotalAsset() {
        return totalAsset;
    }

    public BigDecimal getDailyReturnRate() {
        return dailyReturnRate;
    }

    public BigDecimal getCumulativeReturnRate() {
        return cumulativeReturnRate;
    }
}
