package com.maesungan.onprem.ledger.account.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "account_balances")
public class AccountBalance {

    @Id
    @Column(name = "account_id")
    private Long accountId;

    @Column(name = "cash_balance", nullable = false)
    private Long cashBalance;

    @Column(name = "margin_used", nullable = false)
    private Long marginUsed;

    @Column(name = "available_cash", nullable = false)
    private Long availableCash;

    @Column(name = "stock_evaluation_amount", nullable = false)
    private Long stockEvaluationAmount;

    @Column(name = "total_asset", nullable = false)
    private Long totalAsset;

    @Column(name = "realized_pnl", nullable = false)
    private Long realizedPnl;

    @Column(name = "unrealized_pnl", nullable = false)
    private Long unrealizedPnl;

    @Column(name = "profit_amount", nullable = false)
    private Long profitAmount;

    @Column(name = "profit_rate", nullable = false)
    private BigDecimal profitRate;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected AccountBalance() {
    }

    public static AccountBalance initialize(Long accountId, Long initialCash, LocalDateTime initializedAt) {
        AccountBalance accountBalance = new AccountBalance();
        accountBalance.accountId = accountId;
        accountBalance.cashBalance = initialCash;
        accountBalance.marginUsed = 0L;
        accountBalance.availableCash = initialCash;
        accountBalance.stockEvaluationAmount = 0L;
        accountBalance.totalAsset = initialCash;
        accountBalance.realizedPnl = 0L;
        accountBalance.unrealizedPnl = 0L;
        accountBalance.profitAmount = 0L;
        accountBalance.profitRate = BigDecimal.ZERO;
        accountBalance.version = 0L;
        accountBalance.updatedAt = initializedAt;
        return accountBalance;
    }

    public void deposit(Long amount, LocalDateTime processedAt) {
        this.cashBalance += amount;
        this.availableCash += amount;
        this.totalAsset += amount;
        this.updatedAt = processedAt;
    }

    public void applyBuyExecution(Long executedAmount, LocalDateTime processedAt) {
        this.cashBalance -= executedAmount;
        this.availableCash -= executedAmount;
        this.stockEvaluationAmount += executedAmount;
        this.totalAsset = this.cashBalance + this.stockEvaluationAmount;
        this.updatedAt = processedAt;
    }

    public void applySellExecution(
            Long executedAmount,
            Long costBasisAmount,
            Long realizedPnlAmount,
            LocalDateTime processedAt
    ) {
        this.cashBalance += executedAmount;
        this.availableCash += executedAmount;
        this.stockEvaluationAmount -= costBasisAmount;
        this.realizedPnl += realizedPnlAmount;
        this.profitAmount += realizedPnlAmount;
        this.totalAsset = this.cashBalance + this.stockEvaluationAmount;
        this.updatedAt = processedAt;
    }

    public Long getAccountId() {
        return accountId;
    }

    public Long getCashBalance() {
        return cashBalance;
    }

    public Long getMarginUsed() {
        return marginUsed;
    }

    public Long getAvailableCash() {
        return availableCash;
    }

    public Long getStockEvaluationAmount() {
        return stockEvaluationAmount;
    }

    public Long getTotalAsset() {
        return totalAsset;
    }

    public Long getRealizedPnl() {
        return realizedPnl;
    }

    public Long getUnrealizedPnl() {
        return unrealizedPnl;
    }

    public Long getProfitAmount() {
        return profitAmount;
    }

    public BigDecimal getProfitRate() {
        return profitRate;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
