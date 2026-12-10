package com.incrediblefacts.security;

// The signed-in user taken from a valid token.
public record AuthUser(Long id, String username, String role, long expiresAt) {

    public static final String REQUEST_ATTRIBUTE = "authUser";

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
