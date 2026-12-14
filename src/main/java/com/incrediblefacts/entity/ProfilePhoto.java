package com.incrediblefacts.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// A user's profile photo. The id is a random 32-character value, so photo
// addresses (/api/photos/{id}) cannot be guessed or listed one by one.
@Entity
@Table(name = "profile_photos", indexes = @Index(name = "idx_profile_photos_user", columnList = "userId"))
public class ProfilePhoto {

    @Id
    @Column(length = 32)
    private String id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false, length = 40)
    private String type;

    @Lob
    @Column(columnDefinition = "LONGBLOB", nullable = false)
    private byte[] data;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public byte[] getData() { return data; }
    public void setData(byte[] data) { this.data = data; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
