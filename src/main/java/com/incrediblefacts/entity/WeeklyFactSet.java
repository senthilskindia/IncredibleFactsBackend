package com.incrediblefacts.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// A weekly collection of up to 5 short facts (moved here from Firebase).
@Entity
@Table(name = "weekly_fact_sets")
public class WeeklyFactSet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    // Monday of the week this set is for (optional).
    private LocalDate weekStart;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "weekly_fact_items", joinColumns = @JoinColumn(name = "set_id"))
    @OrderColumn(name = "position")
    @Column(name = "text", columnDefinition = "TEXT")
    private List<String> facts = new ArrayList<>();

    // One optional picture for the whole set, added with POST /api/weekly-facts/{id}/image.
    private String imageUrl;

    private String status;
    private LocalDateTime publishAt;

    // Firebase document id for sets imported from Firebase (avoids duplicates).
    @Column(unique = true)
    private String sourceId;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public LocalDate getWeekStart() { return weekStart; }
    public void setWeekStart(LocalDate weekStart) { this.weekStart = weekStart; }
    public List<String> getFacts() { return facts; }
    public void setFacts(List<String> facts) { this.facts = facts == null ? new ArrayList<>() : new ArrayList<>(facts); }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getStatus() { return status; } // null on older rows = published
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getPublishAt() { return publishAt; }
    public void setPublishAt(LocalDateTime publishAt) { this.publishAt = publishAt; }
    public String getSourceId() { return sourceId; }
    public void setSourceId(String sourceId) { this.sourceId = sourceId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
