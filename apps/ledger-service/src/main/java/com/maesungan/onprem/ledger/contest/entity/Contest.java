package com.maesungan.onprem.ledger.contest.entity;

import com.maesungan.onprem.event.contest.ContestEvent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "contests")
public class Contest {

    @Id
    @Column(name = "id")
    private Long contestId;

    @Column(name = "name", nullable = false)
    private String title;

    @Column(name = "status", nullable = false, columnDefinition = "enum('READY','ACTIVE','ENDED','CANCELED')")
    private String status;

    @Column(name = "initial_seed_amount", nullable = false)
    private Long initialCash;

    @Column(name = "started_at")
    private LocalDateTime startsAt;

    @Column(name = "ended_at")
    private LocalDateTime endsAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Contest() {
    }

    public static Contest from(ContestEvent event, LocalDateTime syncedAt) {
        Contest contest = new Contest();
        contest.contestId = event.contestId();
        contest.title = event.title();
        contest.status = normalizeStatus(event.status());
        contest.initialCash = event.initialCash();
        contest.startsAt = event.startsAt();
        contest.endsAt = event.endsAt();
        contest.createdAt = firstNonNull(event.createdAt(), event.updatedAt(), syncedAt);
        contest.updatedAt = firstNonNull(event.updatedAt(), event.createdAt(), syncedAt);
        return contest;
    }

    public boolean isNewerThan(ContestEvent event) {
        return updatedAt != null
                && event.updatedAt() != null
                && updatedAt.isAfter(event.updatedAt());
    }

    public void applySnapshot(ContestEvent event, LocalDateTime syncedAt) {
        if (StringUtils.hasText(event.title())) {
            this.title = event.title();
        }
        if (StringUtils.hasText(event.status())) {
            this.status = normalizeStatus(event.status());
        }
        if (event.initialCash() != null) {
            this.initialCash = event.initialCash();
        }
        if (event.startsAt() != null) {
            this.startsAt = event.startsAt();
        }
        if (event.endsAt() != null) {
            this.endsAt = event.endsAt();
        }
        if (event.createdAt() != null) {
            this.createdAt = event.createdAt();
        }
        this.updatedAt = firstNonNull(event.updatedAt(), event.createdAt(), syncedAt);
    }

    public void markStatus(String status, ContestEvent event, LocalDateTime syncedAt) {
        if (StringUtils.hasText(status)) {
            this.status = normalizeStatus(status);
        }
        if (event.endsAt() != null) {
            this.endsAt = event.endsAt();
        }
        this.updatedAt = firstNonNull(event.updatedAt(), syncedAt);
    }

    public Long getContestId() {
        return contestId;
    }

    public String getTitle() {
        return title;
    }

    public String getStatus() {
        return status;
    }

    public Long getInitialCash() {
        return initialCash;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public LocalDateTime getEndsAt() {
        return endsAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    private static LocalDateTime firstNonNull(LocalDateTime first, LocalDateTime second) {
        return first == null ? second : first;
    }

    private static LocalDateTime firstNonNull(LocalDateTime first, LocalDateTime second, LocalDateTime third) {
        if (first != null) {
            return first;
        }
        return second == null ? third : second;
    }

    private static String normalizeStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return status;
        }
        return switch (status.trim().toUpperCase()) {
            case "OPEN", "READY", "SCHEDULED" -> "READY";
            case "RUNNING", "ACTIVE", "ONGOING", "IN_PROGRESS" -> "ACTIVE";
            case "CLOSED", "ENDED" -> "ENDED";
            case "DELETED", "INACTIVE", "CANCELED", "CANCELLED" -> "CANCELED";
            default -> status.trim().toUpperCase();
        };
    }
}
