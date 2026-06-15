package com.maesungan.onprem.member.signup.entity;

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
@Table(name = "members")
public class Member {

    /** 로그인 실패가 이 횟수에 도달하면 계정을 정지(SUSPENDED) 처리한다. */
    public static final int MAX_FAILED_LOGIN_ATTEMPTS = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "login_id", nullable = false, length = 50, unique = true)
    private String loginId;

    @Column(name = "email", nullable = false, length = 100, unique = true)
    private String email;

    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Column(name = "nickname", nullable = false, length = 50)
    private String nickname;

    @Column(name = "phone", length = 20, unique = true)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private MemberStatus status;

    @Column(name = "failed_login_count", nullable = false)
    private int failedLoginCount;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    protected Member() {
    }

    private Member(String loginId, String email, String passwordHash, String nickname, String phone) {
        this.loginId = loginId;
        this.email = email;
        this.passwordHash = passwordHash;
        this.nickname = nickname;
        this.phone = phone;
        this.status = MemberStatus.ACTIVE;
        this.failedLoginCount = 0;
    }

    public static Member create(String loginId, String email, String passwordHash, String nickname, String phone) {
        return new Member(loginId, email, passwordHash, nickname, phone);
    }

    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void updateProfile(String nickname, String phone) {
        if (nickname != null) {
            this.nickname = nickname;
        }
        if (phone != null) {
            this.phone = phone;
        }
    }

    public void delete() {
        this.status = MemberStatus.DELETED;
    }

    /**
     * 로그인 실패를 기록한다. 누적 실패 횟수가 {@link #MAX_FAILED_LOGIN_ATTEMPTS} 이상이 되면
     * 활성 계정을 정지(SUSPENDED) 처리한다.
     *
     * @return 이번 실패로 계정이 정지 처리되었으면 {@code true}
     */
    public boolean recordLoginFailure() {
        this.failedLoginCount++;
        if (this.failedLoginCount >= MAX_FAILED_LOGIN_ATTEMPTS && this.status == MemberStatus.ACTIVE) {
            this.status = MemberStatus.SUSPENDED;
            return true;
        }
        return false;
    }

    /** 로그인 성공 시 누적 실패 횟수를 초기화한다. */
    public void resetFailedLoginCount() {
        this.failedLoginCount = 0;
    }

    public boolean isActive() {
        return this.status == MemberStatus.ACTIVE;
    }

    public int getFailedLoginCount() {
        return failedLoginCount;
    }

    public Long getId() {
        return id;
    }

    public String getLoginId() {
        return loginId;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getNickname() {
        return nickname;
    }

    public String getPhone() {
        return phone;
    }

    public MemberStatus getStatus() {
        return status;
    }
}
