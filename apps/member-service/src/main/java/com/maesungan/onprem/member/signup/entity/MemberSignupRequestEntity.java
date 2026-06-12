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
@Table(name = "member_signup_requests")
public class MemberSignupRequestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false, length = 100, unique = true)
    private String requestId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    private Member member;

    @Column(name = "email", nullable = false, length = 100)
    private String email;

    @Column(name = "login_id", nullable = false, length = 50)
    private String loginId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SignupRequestStatus status;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    protected MemberSignupRequestEntity() {
    }

    private MemberSignupRequestEntity(
            String requestId,
            Member member,
            String email,
            String loginId,
            SignupRequestStatus status,
            String failureReason
    ) {
        this.requestId = requestId;
        this.member = member;
        this.email = email;
        this.loginId = loginId;
        this.status = status;
        this.failureReason = failureReason;
    }

    public static MemberSignupRequestEntity requested(String requestId, String email, String loginId) {
        return new MemberSignupRequestEntity(requestId, null, email, loginId, SignupRequestStatus.REQUESTED, null);
    }

    public void succeed(Member member) {
        this.member = member;
        this.status = SignupRequestStatus.SUCCESS;
        this.failureReason = null;
    }

    public void fail(String failureReason) {
        this.status = SignupRequestStatus.FAILED;
        this.failureReason = failureReason;
    }

    public String getRequestId() {
        return requestId;
    }

    public Member getMember() {
        return member;
    }

    public String getEmail() {
        return email;
    }

    public String getLoginId() {
        return loginId;
    }

    public SignupRequestStatus getStatus() {
        return status;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
