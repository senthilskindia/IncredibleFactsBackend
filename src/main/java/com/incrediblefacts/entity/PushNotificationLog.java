package com.incrediblefacts.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// A push message sent from the admin portal.
@Entity
@Table(name = "push_notifications")
public class PushNotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @Column(columnDefinition = "TEXT")
    private String body;

    // Optional app link opened when the notification is tapped.
    private String link;

    private String audience;

    // SENT or FAILED
    private String status;

    @Column(columnDefinition = "TEXT")
    private String error;

    private Long sentById;
    private String sentByName;
    private LocalDateTime sentAt;

    @PrePersist
    protected void onCreate() {
        if (sentAt == null) {
            sentAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }
    public String getAudience() { return audience; }
    public void setAudience(String audience) { this.audience = audience; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    public Long getSentById() { return sentById; }
    public void setSentById(Long sentById) { this.sentById = sentById; }
    public String getSentByName() { return sentByName; }
    public void setSentByName(String sentByName) { this.sentByName = sentByName; }
    public LocalDateTime getSentAt() { return sentAt; }
}
