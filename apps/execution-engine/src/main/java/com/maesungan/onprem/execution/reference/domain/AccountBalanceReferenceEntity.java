package com.maesungan.onprem.execution.reference.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "account_balances")
public class AccountBalanceReferenceEntity {

    @Id
    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "cash_balance", nullable = false)
    private Long cashBalance;

    @Column(name = "available_cash", nullable = false)
    private Long availableCash;

    protected AccountBalanceReferenceEntity() {
    }

    public AccountBalanceReferenceEntity(Long accountId, Long cashBalance, Long availableCash) {
        this.accountId = accountId;
        this.cashBalance = cashBalance;
        this.availableCash = availableCash;
    }

    public Long getAccountId() {
        return accountId;
    }

    public Long getCashBalance() {
        return cashBalance;
    }

    public Long getAvailableCash() {
        return availableCash;
    }
}
