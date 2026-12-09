package com.incrediblefacts.controller;

import com.incrediblefacts.dto.ChangePasswordRequest;
import com.incrediblefacts.entity.User;
import com.incrediblefacts.service.AuthService;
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

    private static Map<String, Object> ok(String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        body.put("code", code);
        body.put("message", message);
        return body;
    }

    private static Map<String, Object> publicUser(User user) {
        Map<String, Object> u = new LinkedHashMap<>();
        u.put("id", user.getId());
        u.put("username", user.getUsername());
        u.put("email", user.getEmail());
        u.put("name", user.getUsername());
        return u;
    }

    // "username" may be the username or the email address.
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String password) {
        User user = authService.login(username, password);
        Map<String, Object> body = ok("LOGIN_SUCCESS", "Welcome back, " + user.getUsername() + "!");
        body.put("user", publicUser(user));
        return ResponseEntity.ok(body);
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody(required = false) User request) {
        User user = authService.register(request);
        Map<String, Object> body = ok("REGISTRATION_SUCCESS",
                "Account created! You can now sign in, " + user.getUsername() + ".");
        body.put("user", publicUser(user));
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    // Accepts the email as a query parameter or as JSON {"email": "..."}.
    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(
            @RequestParam(required = false) String email,
            @RequestBody(required = false) Map<String, String> body) {
        String value = email != null ? email : (body == null ? null : body.get("email"));
        authService.forgotPassword(value);
        return ResponseEntity.ok(ok("FORGOT_PASSWORD_SUCCESS",
                "A temporary password has been sent to your email."));
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Map<String, Object>> deleteUser(@RequestParam(required = false) String email) {
        authService.deleteUserByEmail(email);
        return ResponseEntity.ok(ok("ACCOUNT_DELETED", "Account deleted."));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, Object>> changePassword(
            @RequestBody(required = false) ChangePasswordRequest request) {
        if (request == null) {
            request = new ChangePasswordRequest();
        }
        authService.changePassword(request.getEmail(), request.getCurrentPassword(), request.getNewPassword());
        return ResponseEntity.ok(ok("PASSWORD_CHANGED", "Your password has been changed."));
    }
}
