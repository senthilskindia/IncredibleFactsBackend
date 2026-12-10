package com.incrediblefacts.dto;

import com.incrediblefacts.entity.User;

import java.time.LocalDateTime;

// User as shown in the admin portal. Never includes the password.
public class AdminUserDto {

    private final Long id;
    private final String username;
    private final String email;
    private final String fullName;
    private final String phone;
    private final String location;
    private final LocalDateTime createdAt;
    private final LocalDateTime lastLoginAt;
    private final String role;
    private final String status;

    public AdminUserDto(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.email = user.getEmail();
        this.fullName = user.getFullName();
        this.phone = user.getPhone();
        this.location = user.getLocation();
        this.createdAt = user.getCreatedAt();
        this.lastLoginAt = user.getLastLoginAt();
        this.role = user.getRole() == null ? User.ROLE_USER : user.getRole();
        this.status = user.getStatus() == null ? User.STATUS_ACTIVE : user.getStatus();
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public String getLocation() { return location; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getLastLoginAt() { return lastLoginAt; }
    public String getRole() { return role; }
    public String getStatus() { return status; }
}
