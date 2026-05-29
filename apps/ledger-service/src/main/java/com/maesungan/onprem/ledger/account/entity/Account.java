package com.maesungan.onprem.ledger.account.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    private Long id;

    protected Account() {
    }

    public Long getId() {
        return id;
    }
}
