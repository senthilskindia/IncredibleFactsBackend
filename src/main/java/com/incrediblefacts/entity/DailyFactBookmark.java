package com.incrediblefacts.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// A daily fact a user saved to read later.
// Kept apart from the topic-fact table because daily and topic facts
// have separate ids.
@Entity
@Table(name = "daily_fact_bookmarks",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "daily_fact_id"}))
public class DailyFactBookmark {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "daily_fact_id", nullable = false)
    private Long dailyFactId;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getDailyFactId() { return dailyFactId; }
    public void setDailyFactId(Long dailyFactId) { this.dailyFactId = dailyFactId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
