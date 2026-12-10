package com.incrediblefacts.controller;

import com.incrediblefacts.dto.ChangePasswordRequest;
import com.incrediblefacts.entity.User;
import com.incrediblefacts.security.AuthUser;
import com.incrediblefacts.security.CurrentUser;
import com.incrediblefacts.security.JwtService;
import com.incrediblefacts.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

// Every response is JSON: {"success", "code", "message", ...}.
// Errors are thrown as ApiException and formatted by GlobalExceptionHandler.
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtService jwtService;

    static Map<String, Object> ok(String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        body.put("code", code);
        body.put("message", message);
        return body;
    }

    static Map<String, Object> publicUser(User user) {
        Map<String, Object> u = new LinkedHashMap<>();
        u.put("id", user.getId());
        u.put("username", user.getUsername());
        u.put("email", user.getEmail());
        u.put("name", user.getFullName() == null || user.getFullName().isBlank() ? user.getUsername() : user.getFullName());
        u.put("fullName", user.getFullName());
        u.put("phone", user.getPhone());
        u.put("location", user.getLocation());
        u.put("bio", user.getBio());
        u.put("dateOfBirth", user.getDateOfBirth());
        u.put("profileImage", user.getProfileImageUrl());
        u.put("role", user.getRole() == null ? User.ROLE_USER : user.getRole());
        u.put("status", user.getStatus() == null ? User.STATUS_ACTIVE : user.getStatus());
        return u;
    }

    private static String pick(String param, Map<String, String> body, String key) {
        if (param != null) {
            return param;
        }
        return body == null ? null : body.get(key);
    }

    // "username" may be the username or the email address. Accepts query
    // parameters (current app) or a JSON body.
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String password,
            @RequestBody(required = false) Map<String, String> body,
            HttpServletRequest request) {
        User user = authService.login(pick(username, body, "username"), pick(password, body, "password"),
                CurrentUser.clientAddress(request));
        Map<String, Object> response = ok("LOGIN_SUCCESS", "Welcome back, " + user.getUsername() + "!");
        response.put("token", jwtService.createToken(user, JwtService.APP_TOKEN_LIFETIME));
        response.put("expiresIn", JwtService.APP_TOKEN_LIFETIME.getSeconds());
        response.put("user", publicUser(user));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody(required = false) User request) {
        User user = authService.register(request);
        Map<String, Object> body = ok("REGISTRATION_SUCCESS",
                "Account created! You can now sign in, " + user.getUsername() + ".");
        body.put("user", publicUser(user));
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    // Step 1: email a 6-digit code. Accepts ?email= or JSON {"email": "..."}.
    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(
            @RequestParam(required = false) String email,
            @RequestBody(required = false) Map<String, String> body) {
        authService.requestPasswordReset(pick(email, body, "email"));
        return ResponseEntity.ok(ok("RESET_CODE_SENT",
                "We've emailed you a 6-digit code. Enter it below to set a new password."));
    }

    // Step 2: JSON {"email", "code", "newPassword"}.
    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(@RequestBody(required = false) Map<String, String> body) {
        Map<String, String> b = body == null ? Map.of() : body;
        authService.resetPassword(b.get("email"), b.get("code"), b.get("newPassword"));
        return ResponseEntity.ok(ok("PASSWORD_RESET", "Your password has been reset. You can sign in now."));
    }

    // Deletes the signed-in user's own account.
    @DeleteMapping("/delete")
    public ResponseEntity<Map<String, Object>> deleteUser(HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        authService.deleteUser(me.id());
        return ResponseEntity.ok(ok("ACCOUNT_DELETED", "Account deleted."));
    }

    // Changes the signed-in user's password. The email in the body is ignored;
    // the account comes from the token.
    @PostMapping("/change-password")
    public ResponseEntity<Map<String, Object>> changePassword(
            @RequestBody(required = false) ChangePasswordRequest body,
            HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        ChangePasswordRequest b = body == null ? new ChangePasswordRequest() : body;
        authService.changePassword(me.id(), b.getCurrentPassword(), b.getNewPassword());
        return ResponseEntity.ok(ok("PASSWORD_CHANGED", "Your password has been changed."));
    }
}
