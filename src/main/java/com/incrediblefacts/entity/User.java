package com.incrediblefacts.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {

    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_SUSPENDED = "SUSPENDED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String username;

    @Column(unique = true)
    private String email;

    // PBKDF2 hash (see PasswordHasher). Older accounts may still hold plain
    // text until their next sign-in, when it is upgraded automatically.
    private String password;

    // USER or ADMIN. Empty for accounts created before roles existed (= USER).
    private String role;

    // When the account was created. Empty for users registered before this
    // column was added.
    private LocalDateTime createdAt;

    // Updated on every successful sign-in.
    private LocalDateTime lastLoginAt;

    // ACTIVE or SUSPENDED (empty on older rows = ACTIVE).
    private String status;

    // Profile details from the app's Personal Information screen.
    private String fullName;
    private String phone;
    private String location;

    @Column(columnDefinition = "TEXT")
    private String bio;

    // Stored as DD/MM/YYYY, as entered in the app.
    @Column(name = "date_of_birth", length = 10)
    private String dateOfBirth;

    private String profileImageUrl;

    // Password reset: hash of the 6-digit code, its expiry and failed tries.
    private String resetCodeHash;
    private LocalDateTime resetCodeExpiresAt;
    private Integer resetCodeAttempts;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (role == null) {
            role = ROLE_USER;
        }
    }

    public boolean isAdmin() {
        return ROLE_ADMIN.equals(role);
    }

    public boolean isSuspended() {
        return STATUS_SUSPENDED.equals(status);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(LocalDateTime lastLoginAt) { this.lastLoginAt = lastLoginAt; }

    public String getResetCodeHash() { return resetCodeHash; }
    public void setResetCodeHash(String resetCodeHash) { this.resetCodeHash = resetCodeHash; }

    public LocalDateTime getResetCodeExpiresAt() { return resetCodeExpiresAt; }
    public void setResetCodeExpiresAt(LocalDateTime resetCodeExpiresAt) { this.resetCodeExpiresAt = resetCodeExpiresAt; }

    public Integer getResetCodeAttempts() { return resetCodeAttempts; }
    public void setResetCodeAttempts(Integer resetCodeAttempts) { this.resetCodeAttempts = resetCodeAttempts; }

    public String getStatus() { return status == null ? STATUS_ACTIVE : status; }
    public void setStatus(String status) { this.status = status; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(String dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getProfileImageUrl() { return profileImageUrl; }
    public void setProfileImageUrl(String profileImageUrl) { this.profileImageUrl = profileImageUrl; }
}
