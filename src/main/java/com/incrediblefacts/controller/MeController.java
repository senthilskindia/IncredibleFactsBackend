package com.incrediblefacts.controller;

import com.incrediblefacts.security.AuthUser;
import com.incrediblefacts.security.CurrentUser;
import com.incrediblefacts.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// The signed-in user's own account (used by the app to confirm a saved session).
@RestController
public class MeController {

    @Autowired
    private AuthService authService;

    @GetMapping("/api/me")
    public Map<String, Object> me(HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        return AuthController.publicUser(authService.getById(me.id()));
    }
}
