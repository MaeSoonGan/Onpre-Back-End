package com.maesungan.onprem.ledger.account.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import java.time.LocalDateTime;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "contest_id", nullable = false)
    private Long contestId;

    @Column(name = "account_type", nullable = false, columnDefinition = "enum('BASIC','CONTEST')")
    private String accountType;

    @Column(name = "status", nullable = false, columnDefinition = "enum('ACTIVE','CLOSED')")
    private String status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Account() {
    }

    public static Account create(Long memberId, Long contestId, LocalDateTime createdAt) {
        Account account = new Account();
        account.memberId = memberId;
        account.contestId = contestId;
        account.accountType = Long.valueOf(0L).equals(contestId) ? "BASIC" : "CONTEST";
        account.status = "ACTIVE";
        account.createdAt = createdAt;
        account.updatedAt = createdAt;
        return account;
    }

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getContestId() {
        return contestId;
    }

    public String getAccountType() {
        return accountType;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
