package com.incrediblefacts.dto;

import com.incrediblefacts.entity.User;

import java.time.LocalDateTime;

// User as shown in the admin portal. Never includes the password.
public class AdminUserDto {

    private final Long id;
    private final String username;
    private final String email;
    private final LocalDateTime createdAt;
    private final LocalDateTime lastLoginAt;
    private final String role;

    public AdminUserDto(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.email = user.getEmail();
        this.createdAt = user.getCreatedAt();
        this.lastLoginAt = user.getLastLoginAt();
        this.role = user.getRole() == null ? User.ROLE_USER : user.getRole();
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getLastLoginAt() { return lastLoginAt; }
    public String getRole() { return role; }
}
