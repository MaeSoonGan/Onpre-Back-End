package com.maesungan.onprem.execution.reference.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "accounts")
public class AccountReferenceEntity {

    @Id
    @Column(name = "id", nullable = false)
    private Long accountId;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "contest_id", nullable = false)
    private Long contestId;

    protected AccountReferenceEntity() {
    }

    public AccountReferenceEntity(Long accountId, Long memberId, Long contestId) {
        this.accountId = accountId;
        this.memberId = memberId;
        this.contestId = contestId;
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
}
