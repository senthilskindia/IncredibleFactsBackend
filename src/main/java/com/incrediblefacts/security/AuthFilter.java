package com.incrediblefacts.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.exception.GlobalExceptionHandler;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.regex.Pattern;

// Checks the "Authorization: Bearer <token>" header and decides who may call
// each endpoint:
//   public      – sign in/up, password reset, reading facts and images, health
//   signed in   – change password, delete own account, likes, saves,
//                 feedback, /api/me/**
//   admin       – /api/admin/** and anything that changes facts or images
// Registered in WebSecurityConfig (not as a @Component, to avoid running twice).
public class AuthFilter extends OncePerRequestFilter {

    private static final Pattern LIKE_PATH = Pattern.compile("^/api/(facts|daily-facts)/\\d+/(like|save)/?$");

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;
    private final UserStatusCache userStatusCache;

    public AuthFilter(JwtService jwtService, ObjectMapper objectMapper, UserStatusCache userStatusCache) {
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
        this.userStatusCache = userStatusCache;
    }

    enum Access { PUBLIC, USER, ADMIN }

    static Access requiredAccess(String method, String path) {
        if ("OPTIONS".equalsIgnoreCase(method)) {
            return Access.PUBLIC;
        }
        boolean read = "GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method);

        if (path.equals("/api/admin/auth/login")) {
            return Access.PUBLIC;
        }
        if (path.startsWith("/api/admin/")) {
            return Access.ADMIN;
        }
        if (LIKE_PATH.matcher(path).matches()
                || path.startsWith("/api/me")
                || path.equals("/api/auth/change-password")
                || path.equals("/api/auth/delete")
                || (path.equals("/api/feedback") && !read)) {
            return Access.USER;
        }
        boolean content = path.startsWith("/api/facts")
                || path.startsWith("/api/daily-facts")
                || path.startsWith("/api/images")
                || path.startsWith("/api/photos")
                || path.startsWith("/api/weekly-facts");
        if (content && !read) {
            return Access.ADMIN;
        }
        return Access.PUBLIC;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Access access = requiredAccess(request.getMethod(), request.getRequestURI());
        String header = request.getHeader("Authorization");
        String token = header != null && header.startsWith("Bearer ") ? header.substring(7).trim() : null;

        AuthUser user = null;
        if (token != null && !token.isEmpty()) {
            try {
                user = jwtService.parse(token);
                request.setAttribute(AuthUser.REQUEST_ATTRIBUTE, user);
            } catch (ApiException e) {
                if (access != Access.PUBLIC) {
                    write(response, e.getStatus(), e.getCode(), e.getMessage());
                    return;
                }
                // Public endpoint: ignore a stale token.
            }
        }

        if (access != Access.PUBLIC && user == null) {
            write(response, HttpStatus.UNAUTHORIZED, "AUTH_REQUIRED", "Please sign in to continue.");
            return;
        }
        if (access != Access.PUBLIC && userStatusCache != null && userStatusCache.isSuspended(user.id())) {
            write(response, HttpStatus.FORBIDDEN, "ACCOUNT_SUSPENDED",
                    "Your account has been suspended. Please contact support.");
            return;
        }
        if (access == Access.ADMIN && !user.isAdmin()) {
            write(response, HttpStatus.FORBIDDEN, "ADMIN_ONLY", "This action needs an admin account.");
            return;
        }
        chain.doFilter(request, response);
    }

    private void write(HttpServletResponse response, HttpStatus status, String code, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(),
                GlobalExceptionHandler.body(status, code, message, null).getBody());
    }
}
