package com.incrediblefacts.controller;

import com.incrediblefacts.security.AuthUser;
import com.incrediblefacts.security.CurrentUser;
import com.incrediblefacts.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

// The signed-in user's own account and profile.
@RestController
public class MeController {

    @Autowired
    private AuthService authService;

    @GetMapping("/api/me")
    public Map<String, Object> me(HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        return AuthController.publicUser(authService.getById(me.id()));
    }

    // Body: {"name", "email", "phone", "dateOfBirth", "location", "bio"} (all optional).
    // The photo has its own endpoints: POST/DELETE /api/me/photo.
    @PutMapping("/api/me")
    public Map<String, Object> updateProfile(@RequestBody(required = false) Map<String, String> body,
                                             HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        Map<String, Object> response = AuthController.ok("PROFILE_UPDATED", "Your profile has been updated.");
        response.put("user", AuthController.publicUser(authService.updateProfile(me.id(), body == null ? Map.of() : body)));
        return response;
    }
}
