package com.maesungan.onprem.member.signup.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "member_command_requests")
public class MemberCommandRequestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false, length = 100, unique = true)
    private String requestId;

    @Column(name = "request_hash", length = 64)
    private String requestHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "command_type", nullable = false, length = 30)
    private MemberCommandType commandType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    private Member member;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SignupRequestStatus status;

    @Column(name = "reason", length = 255)
    private String reason;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    protected MemberCommandRequestEntity() {
    }

    private MemberCommandRequestEntity(String requestId, String requestHash, MemberCommandType commandType) {
        this.requestId = requestId;
        this.requestHash = requestHash;
        this.commandType = commandType;
        this.status = SignupRequestStatus.REQUESTED;
    }

    public static MemberCommandRequestEntity requested(String requestId, String requestHash, MemberCommandType commandType) {
        return new MemberCommandRequestEntity(requestId, requestHash, commandType);
    }

    public void succeed(Member member) {
        this.member = member;
        this.status = SignupRequestStatus.SUCCESS;
        this.reason = null;
    }

    public void fail(String reason) {
        this.status = SignupRequestStatus.FAILED;
        this.reason = reason;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getRequestHash() {
        return requestHash;
    }

    public MemberCommandType getCommandType() {
        return commandType;
    }

    public Member getMember() {
        return member;
    }

    public SignupRequestStatus getStatus() {
        return status;
    }

    public String getReason() {
        return reason;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
