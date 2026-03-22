package com.incrediblefacts.controller;
import com.incrediblefacts.dto.ChangePasswordRequest;
import org.springframework.http.HttpStatus;


import com.incrediblefacts.entity.User;
import com.incrediblefacts.service.AuthService;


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

        @PostMapping("/forgot-password")
        public ResponseEntity<String> forgotPassword(@RequestParam String email) {
            boolean result = authService.forgotPassword(email);

            if (result) {
                return ResponseEntity.ok("Temporary password has been sent to your email.");
            } else {
                return ResponseEntity.status(404).body("User not found");
            }
        }

        @DeleteMapping("/delete")
        public ResponseEntity<?> deleteUser(@RequestParam String email) {
            if (email == null || email.isEmpty()) {
                return ResponseEntity.badRequest().body("Email is required");
            }

            boolean deleted = authService.deleteUserByEmail(email);
            if (deleted) {
                return ResponseEntity.ok("User deleted successfully");
            } else {
                return ResponseEntity.badRequest().body("User not found");
            }
        }
        @PostMapping("/change-password")
        public ResponseEntity<?> changePassword(@RequestBody ChangePasswordRequest request) {
            boolean changed = authService.changePassword(request.getEmail(), request.getCurrentPassword(), request.getNewPassword());

            if (changed) {
                return ResponseEntity.ok("Password changed successfully");
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Current password is incorrect or user not found");
            }
        }


    }


