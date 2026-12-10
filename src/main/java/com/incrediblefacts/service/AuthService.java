package com.incrediblefacts.service;

import com.incrediblefacts.entity.User;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.repository.FactLikeRepository;
import com.incrediblefacts.repository.UserRepository;
import com.incrediblefacts.security.AttemptLimiter;
import com.incrediblefacts.security.PasswordHasher;
import com.incrediblefacts.validation.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

// Business rules for sign-in and accounts. Every failure throws an
// ApiException with a user-friendly message (shown in the app's toast).
@Service
public class AuthService {

    public static final int RESET_CODE_MINUTES = 15;
    public static final int MAX_RESET_CODE_TRIES = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AttemptLimiter attemptLimiter;

    @Autowired
    private MailService mailService;

    @Autowired
    private FactLikeRepository likeRepository;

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

    public User getById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_FOUND",
                "Your account no longer exists. Please sign in again."));
    }

    public User login(String identifier, String password, String clientAddress) {
        new Validator()
                .required("username", identifier, "Email or username")
                .required("password", password, "Password")
                .throwIfInvalid();

        attemptLimiter.checkLogin(identifier, clientAddress);

        Optional<User> found = findAccount(identifier);
        if (found.isEmpty()) {
            attemptLimiter.loginFailed(identifier, clientAddress);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_FOUND",
                    "No account found with these details. Please check them or sign up.",
                    Map.of("username", "No account found."));
        }
        User user = found.get();
        if (!PasswordHasher.matches(password, user.getPassword())) {
            attemptLimiter.loginFailed(identifier, clientAddress);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_PASSWORD",
                    "Incorrect password. Please try again.",
                    Map.of("password", "Incorrect password."));
        }

        attemptLimiter.loginSucceeded(identifier, clientAddress);
        if (!PasswordHasher.isHashed(user.getPassword())) {
            // Upgrade an old plain-text password now that we know it.
            user.setPassword(PasswordHasher.hash(password));
        }
        user.setLastLoginAt(LocalDateTime.now());
        return userRepository.save(user);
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
        user.setPassword(PasswordHasher.hash(password));
        user.setRole(User.ROLE_USER);
        return userRepository.save(user);
    }

    // Step 1 of "forgot password": email a 6-digit code valid for 15 minutes.
    // The current password keeps working until the reset is completed.
    public void requestPasswordReset(String email) {
        String value = clean(email);
        new Validator().required("email", value, "Email").email("email", value).throwIfInvalid();

        User user = userRepository.findFirstByEmailIgnoreCase(value).orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND",
                "No account found with this email.",
                Map.of("email", "No account found with this email.")));

        attemptLimiter.checkAndRecordResetRequest(value);

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        user.setResetCodeHash(PasswordHasher.hash(code));
        user.setResetCodeExpiresAt(LocalDateTime.now().plusMinutes(RESET_CODE_MINUTES));
        user.setResetCodeAttempts(0);
        userRepository.save(user);

        mailService.send(user.getEmail(), "Your Incredible Facts reset code",
                "Hi " + user.getUsername() + ",\n\n"
                        + "Your password reset code is: " + code + "\n\n"
                        + "It expires in " + RESET_CODE_MINUTES + " minutes. "
                        + "If you didn't ask to reset your password, you can ignore this email.\n\n"
                        + "— Incredible Facts");
    }

    // Step 2: check the code and set the new password.
    public void resetPassword(String email, String code, String newPassword) {
        String value = clean(email);
        String cleanCode = clean(code);
        new Validator()
                .required("email", value, "Email").email("email", value)
                .required("code", cleanCode, "Code")
                .check(cleanCode == null || cleanCode.matches("\\d{6}"), "code", "Enter the 6-digit code from the email.")
                .required("newPassword", newPassword, "New password")
                .strongPassword("newPassword", newPassword)
                .throwIfInvalid();

        User user = userRepository.findFirstByEmailIgnoreCase(value).orElseThrow(() ->
                ApiException.notFound("ACCOUNT_NOT_FOUND", "No account found with this email."));

        if (user.getResetCodeHash() == null || user.getResetCodeExpiresAt() == null
                || user.getResetCodeExpiresAt().isBefore(LocalDateTime.now())) {
            clearResetCode(user);
            throw new ApiException(HttpStatus.BAD_REQUEST, "CODE_EXPIRED",
                    "This code has expired. Please request a new one.",
                    Map.of("code", "Code expired."));
        }
        int tries = user.getResetCodeAttempts() == null ? 0 : user.getResetCodeAttempts();
        if (tries >= MAX_RESET_CODE_TRIES) {
            clearResetCode(user);
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS",
                    "Too many wrong codes. Please request a new one.",
                    Map.of("code", "Too many wrong codes."));
        }
        if (!PasswordHasher.matches(cleanCode, user.getResetCodeHash())) {
            user.setResetCodeAttempts(tries + 1);
            userRepository.save(user);
            int left = MAX_RESET_CODE_TRIES - tries - 1;
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CODE",
                    "That code isn't right. " + (left > 0 ? left + (left == 1 ? " try" : " tries") + " left." : "Please request a new one."),
                    Map.of("code", "Incorrect code."));
        }

        user.setPassword(PasswordHasher.hash(newPassword));
        clearResetCode(user);
    }

    private void clearResetCode(User user) {
        user.setResetCodeHash(null);
        user.setResetCodeExpiresAt(null);
        user.setResetCodeAttempts(null);
        userRepository.save(user);
    }

    public void deleteUser(Long userId) {
        User user = getById(userId);
        likeRepository.deleteByUserId(user.getId());
        userRepository.delete(user);
    }

    public void changePassword(Long userId, String currentPassword, String newPassword) {
        new Validator()
                .required("currentPassword", currentPassword, "Current password")
                .required("newPassword", newPassword, "New password")
                .strongPassword("newPassword", newPassword)
                .check(newPassword == null || !newPassword.equals(currentPassword), "newPassword",
                        "New password must be different from the current password.")
                .throwIfInvalid();

        User user = getById(userId);
        if (!PasswordHasher.matches(currentPassword, user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_PASSWORD",
                    "Your current password is incorrect.",
                    Map.of("currentPassword", "Incorrect password."));
        }
        user.setPassword(PasswordHasher.hash(newPassword));
        userRepository.save(user);
    }
}
