package com.incrediblefacts.security;

import com.incrediblefacts.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;

// Reads the signed-in user that AuthFilter put on the request.
public final class CurrentUser {

    private CurrentUser() {
    }

    public static AuthUser require(HttpServletRequest request) {
        Object value = request.getAttribute(AuthUser.REQUEST_ATTRIBUTE);
        if (value instanceof AuthUser user) {
            return user;
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "AUTH_REQUIRED", "Please sign in to continue.");
    }

    public static String clientAddress(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
