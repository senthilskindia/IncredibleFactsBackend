package com.incrediblefacts.validation;

import com.incrediblefacts.exception.ApiException;
import org.springframework.http.HttpStatus;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

// Collects field errors and throws one 400 VALIDATION_ERROR with all of them.
//   new Validator().required("email", email, "Email").email("email", email).throwIfInvalid();
public class Validator {

    public static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    public static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._]{3,30}$");

    private final Map<String, String> errors = new LinkedHashMap<>();

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private Validator add(String field, String message) {
        errors.putIfAbsent(field, message);
        return this;
    }

    public Validator required(String field, String value, String label) {
        return isBlank(value) ? add(field, label + " is required.") : this;
    }

    public Validator maxLength(String field, String value, int max, String label) {
        if (value != null && value.trim().length() > max) {
            add(field, label + " must be " + max + " characters or fewer.");
        }
        return this;
    }

    public Validator email(String field, String value) {
        if (!isBlank(value) && !EMAIL.matcher(value.trim()).matches()) {
            add(field, "Please enter a valid email address.");
        }
        return this;
    }

    public Validator username(String field, String value) {
        if (!isBlank(value) && !USERNAME.matcher(value.trim()).matches()) {
            add(field, "Username must be 3–30 characters: letters, numbers, dots or underscores.");
        }
        return this;
    }

    // Same rules as the app: 8+ characters with upper, lower case and a number.
    public Validator strongPassword(String field, String value) {
        if (isBlank(value)) {
            return this;
        }
        if (value.length() < 8) return add(field, "Password must be at least 8 characters.");
        if (value.length() > 64) return add(field, "Password must be 64 characters or fewer.");
        if (!value.matches(".*[a-z].*")) return add(field, "Password must contain a lowercase letter.");
        if (!value.matches(".*[A-Z].*")) return add(field, "Password must contain an uppercase letter.");
        if (!value.matches(".*\\d.*")) return add(field, "Password must contain a number.");
        return this;
    }

    public Validator oneOf(String field, String value, java.util.Collection<String> allowed, String label) {
        if (!isBlank(value) && !allowed.contains(value)) {
            add(field, label + " must be one of: " + String.join(", ", allowed) + ".");
        }
        return this;
    }

    public Validator check(boolean ok, String field, String message) {
        return ok ? this : add(field, message);
    }

    public void throwIfInvalid() {
        if (errors.isEmpty()) {
            return;
        }
        String message = errors.size() == 1
                ? errors.values().iterator().next()
                : "Please fix the highlighted fields.";
        throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message, errors);
    }
}
