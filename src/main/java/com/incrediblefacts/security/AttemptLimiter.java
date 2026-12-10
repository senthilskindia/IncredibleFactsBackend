package com.incrediblefacts.security;

import com.incrediblefacts.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Simple in-memory limits against password guessing and email spamming.
//   sign-in: 5 failed tries per account + device address in 15 minutes
//   reset:   3 code requests per email in 15 minutes
// Counts reset when the server restarts (fine for a single server).
@Component
public class AttemptLimiter {

    public static final int MAX_LOGIN_FAILURES = 5;
    public static final int MAX_RESET_REQUESTS = 3;
    public static final Duration WINDOW = Duration.ofMinutes(15);

    private final Map<String, Deque<Long>> events = new ConcurrentHashMap<>();

    private Deque<Long> recent(String key) {
        Deque<Long> deque = events.computeIfAbsent(key, k -> new ArrayDeque<>());
        long cutoff = System.currentTimeMillis() - WINDOW.toMillis();
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst() < cutoff) {
                deque.pollFirst();
            }
        }
        return deque;
    }

    private void ensureBelow(String key, int max, String code, String what) {
        Deque<Long> deque = recent(key);
        synchronized (deque) {
            if (deque.size() >= max) {
                long waitMs = deque.peekFirst() + WINDOW.toMillis() - System.currentTimeMillis();
                long minutes = Math.max(1, (waitMs + 59_999) / 60_000);
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, code,
                        "Too many " + what + ". Please try again in " + minutes
                                + (minutes == 1 ? " minute." : " minutes."));
            }
        }
    }

    private void record(String key) {
        Deque<Long> deque = recent(key);
        synchronized (deque) {
            deque.addLast(System.currentTimeMillis());
        }
    }

    private static String loginKey(String identifier, String clientAddress) {
        return "login|" + (identifier == null ? "" : identifier.trim().toLowerCase()) + "|" + clientAddress;
    }

    public void checkLogin(String identifier, String clientAddress) {
        ensureBelow(loginKey(identifier, clientAddress), MAX_LOGIN_FAILURES, "TOO_MANY_ATTEMPTS",
                "sign-in attempts");
    }

    public void loginFailed(String identifier, String clientAddress) {
        record(loginKey(identifier, clientAddress));
    }

    public void loginSucceeded(String identifier, String clientAddress) {
        events.remove(loginKey(identifier, clientAddress));
    }

    public void checkAndRecordResetRequest(String email) {
        String key = "reset|" + (email == null ? "" : email.trim().toLowerCase());
        ensureBelow(key, MAX_RESET_REQUESTS, "TOO_MANY_REQUESTS", "reset requests");
        record(key);
    }
}
