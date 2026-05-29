package com.maesungan.onprem.ledger.transaction.entity;

import com.maesungan.onprem.ledger.account.entity.Account;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "account_transactions")
public class AccountTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "contest_id", nullable = false)
    private Long contestId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private TransactionType type;

    @Column(name = "stock_id")
    private Long stockId;

    @Column(name = "stock_code")
    private String stockCode;

    @Column(name = "stock_name")
    private String stockName;

    @Column(name = "price")
    private Long price;

    @Column(name = "quantity")
    private Long quantity;

    @Column(name = "amount", nullable = false)
    private Long amount;

    @Column(name = "balance_after", nullable = false)
    private Long balanceAfter;

    @Column(name = "before_cash")
    private Long beforeCash;

    @Column(name = "after_cash")
    private Long afterCash;

    @Column(name = "before_available_cash")
    private Long beforeAvailableCash;

    @Column(name = "after_available_cash")
    private Long afterAvailableCash;

    @Enumerated(EnumType.STRING)
    @Column(name = "reference_type")
    private ReferenceType referenceType;

    @Column(name = "description")
    private String description;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected AccountTransaction() {
    }

    public static AccountTransaction deposit(
            Account account,
            Long amount,
            Long balanceAfter,
            Long beforeCash,
            Long beforeAvailableCash,
            Long afterAvailableCash,
            String description,
            LocalDateTime processedAt
    ) {
        AccountTransaction transaction = new AccountTransaction();
        transaction.accountId = account.getId();
        transaction.memberId = account.getMemberId();
        transaction.contestId = account.getContestId();
        transaction.type = TransactionType.DEPOSIT;
        transaction.price = amount;
        transaction.amount = amount;
        transaction.balanceAfter = balanceAfter;
        transaction.beforeCash = beforeCash;
        transaction.afterCash = balanceAfter;
        transaction.beforeAvailableCash = beforeAvailableCash;
        transaction.afterAvailableCash = afterAvailableCash;
        transaction.referenceType = ReferenceType.DEPOSIT;
        transaction.description = description;
        transaction.createdAt = processedAt;
        return transaction;
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Long getAmount() {
        return amount;
    }

    public Long getPrice() {
        return price;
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

    public Long getBalanceAfter() {
        return balanceAfter;
    }

    public TransactionType getType() {
        return type;
    }
}
