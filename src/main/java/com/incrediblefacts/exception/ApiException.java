package com.incrediblefacts.exception;

import org.springframework.http.HttpStatus;

import java.util.Collections;
import java.util.Map;

// Thrown by controllers/services to return a clear JSON error, e.g.
// {"success":false,"status":401,"code":"INVALID_PASSWORD","message":"Incorrect password..."}
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final Map<String, String> errors;

    public ApiException(HttpStatus status, String code, String message) {
        this(status, code, message, Collections.emptyMap());
    }

    public ApiException(HttpStatus status, String code, String message, Map<String, String> errors) {
        super(message);
        this.status = status;
        this.code = code;
        this.errors = errors == null ? Collections.emptyMap() : errors;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public Map<String, String> getErrors() { return errors; }

    public static ApiException notFound(String code, String message) {
        return new ApiException(HttpStatus.NOT_FOUND, code, message);
    }

    public static ApiException badRequest(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message);
    }
}
