package com.incrediblefacts.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// A topic fact a user saved to read later.
@Entity
@Table(name = "fact_bookmarks",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "fact_id"}))
public class FactBookmark {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "fact_id", nullable = false)
    private Long factId;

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
    public Long getFactId() { return factId; }
    public void setFactId(Long factId) { this.factId = factId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
