
    package com.incredibleFacts.controller;


import com.incredibleFacts.entity.User;
import com.incredibleFacts.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

    @RestController
    @RequestMapping("/api/auth")
    public class AuthController {

        @Autowired
        private AuthService authService;

        @PostMapping("/login")
        public ResponseEntity<String> login(@RequestParam String username, @RequestParam String password) {
            boolean isAuthenticated = authService.authenticate(username, password);

            if (isAuthenticated) {
                return ResponseEntity.ok("Login Successful");
            } else {
                return ResponseEntity.status(401).body("Invalid Credentials");
            }
        }

        @PostMapping("/register")
        public ResponseEntity<String> register(@RequestBody User request) {
            boolean isRegistered = authService.register(request);

            if (isRegistered) {
                return ResponseEntity.ok("Registration Successful");
            } else {
                return ResponseEntity.status(400).body("Username already exists");
            }
        }
    }


