package com.incrediblefacts.service;

import com.incrediblefacts.entity.User;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.repository.UserRepository;
import com.incrediblefacts.validation.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

// Business rules for sign-in and accounts. Every failure throws an
// ApiException with a user-friendly message (shown in the app's toast).
@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    private static String clean(String value) {
        return value == null ? null : value.trim();
    }

    // Find by username, or by email when the identifier contains "@".
    private Optional<User> findAccount(String identifier) {
        String id = clean(identifier);
        if (Validator.isBlank(id)) {
            return Optional.empty();
        }
        Optional<User> byEmail = id.contains("@")
                ? userRepository.findFirstByEmailIgnoreCase(id)
                : Optional.empty();
        return byEmail.isPresent() ? byEmail : userRepository.findFirstByUsernameIgnoreCase(id);
    }

    public User login(String identifier, String password) {
        new Validator()
                .required("username", identifier, "Email or username")
                .required("password", password, "Password")
                .throwIfInvalid();

        User user = findAccount(identifier).orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_FOUND",
                "No account found with these details. Please check them or sign up.",
                Map.of("username", "No account found.")));

        if (user.getPassword() == null || !user.getPassword().equals(password)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_PASSWORD",
                    "Incorrect password. Please try again.",
                    Map.of("password", "Incorrect password."));
        }

        user.setLastLoginAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    // Kept for existing callers: true when the credentials are valid.
    public boolean authenticate(String username, String password) {
        try {
            login(username, password);
            return true;
        } catch (ApiException e) {
            return false;
        }
    }

    public User register(User request) {
        if (request == null) {
            throw ApiException.badRequest("INVALID_REQUEST", "Registration details are missing.");
        }
        String username = clean(request.getUsername());
        String email = clean(request.getEmail());
        String password = request.getPassword();

        new Validator()
                .required("username", username, "Username").username("username", username)
                .required("email", email, "Email").email("email", email).maxLength("email", email, 120, "Email")
                .required("password", password, "Password").strongPassword("password", password)
                .throwIfInvalid();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN",
                    "An account with this email already exists. Try signing in instead.",
                    Map.of("email", "This email is already registered."));
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "USERNAME_TAKEN",
                    "This username is already taken. Please choose another.",
                    Map.of("username", "This username is taken."));
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email.toLowerCase());
        user.setPassword(password);
        return userRepository.save(user);
    }

    public void forgotPassword(String email) {
        String value = clean(email);
        new Validator().required("email", value, "Email").email("email", value).throwIfInvalid();

        User user = userRepository.findFirstByEmailIgnoreCase(value).orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND",
                "No account found with this email.",
                Map.of("email", "No account found with this email.")));

        String tempPassword = UUID.randomUUID().toString().substring(0, 8);
        user.setPassword(tempPassword);
        userRepository.save(user);
        System.out.println("Temporary password for " + value + " is: " + tempPassword);
    }

    public void deleteUserByEmail(String email) {
        String value = clean(email);
        new Validator().required("email", value, "Email").email("email", value).throwIfInvalid();
        User user = userRepository.findFirstByEmailIgnoreCase(value).orElseThrow(() ->
                ApiException.notFound("ACCOUNT_NOT_FOUND", "No account found with this email."));
        userRepository.delete(user);
    }

    public void changePassword(String email, String currentPassword, String newPassword) {
        new Validator()
                .required("email", email, "Email").email("email", email)
                .required("currentPassword", currentPassword, "Current password")
                .required("newPassword", newPassword, "New password")
                .strongPassword("newPassword", newPassword)
                .check(newPassword == null || !newPassword.equals(currentPassword), "newPassword",
                        "New password must be different from the current password.")
                .throwIfInvalid();

        User user = userRepository.findFirstByEmailIgnoreCase(clean(email)).orElseThrow(() ->
                ApiException.notFound("ACCOUNT_NOT_FOUND", "No account found with this email."));

        if (!currentPassword.equals(user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_PASSWORD",
                    "Your current password is incorrect.",
                    Map.of("currentPassword", "Incorrect password."));
        }
        user.setPassword(newPassword);
        userRepository.save(user);
    }
}
