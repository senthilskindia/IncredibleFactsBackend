package com.incrediblefacts.controller;

import com.incrediblefacts.entity.User;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.security.AuthUser;
import com.incrediblefacts.security.CurrentUser;
import com.incrediblefacts.security.JwtService;
import com.incrediblefacts.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

// Sign-in for the admin portal. Only accounts with role ADMIN get a token
// (see AdminBootstrap / app.admin.emails).
@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtService jwtService;

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody(required = false) Map<String, String> body,
                                                     HttpServletRequest request) {
        Map<String, String> b = body == null ? Map.of() : body;
        String identifier = b.getOrDefault("email", b.get("username"));
        User user = authService.login(identifier, b.get("password"), CurrentUser.clientAddress(request));
        if (!user.isAdmin()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ADMIN_ONLY",
                    "This account doesn't have admin access.");
        }
        Map<String, Object> response = AuthController.ok("LOGIN_SUCCESS", "Welcome, " + user.getUsername() + "!");
        response.put("token", jwtService.createToken(user, JwtService.ADMIN_TOKEN_LIFETIME));
        response.put("expiresIn", JwtService.ADMIN_TOKEN_LIFETIME.getSeconds());
        response.put("user", AuthController.publicUser(user));
        return ResponseEntity.ok(response);
    }

    // The signed-in admin (used by the portal to check its session).
    @GetMapping("/me")
    public Map<String, Object> me(HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        return AuthController.publicUser(authService.getById(me.id()));
    }
}
