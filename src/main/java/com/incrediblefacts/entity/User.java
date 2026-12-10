package com.incrediblefacts.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {

    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";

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
}
