package com.incrediblefacts.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.incrediblefacts.entity.User;
import com.incrediblefacts.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

// Issues and checks signed JSON Web Tokens (HS256) using only the JDK.
@Component
public class JwtService {

    public static final Duration APP_TOKEN_LIFETIME = Duration.ofDays(30);
    public static final Duration ADMIN_TOKEN_LIFETIME = Duration.ofHours(12);

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();
    private static final String HEADER = B64.encodeToString(
            "{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final byte[] secret;
    private final ObjectMapper mapper = new ObjectMapper();

    public JwtService(@Value("${app.jwt.secret:}") String configuredSecret) {
        if (configuredSecret == null || configuredSecret.isBlank()) {
            byte[] random = new byte[48];
            new SecureRandom().nextBytes(random);
            this.secret = random;
            System.out.println("WARNING: app.jwt.secret is not set. Using a temporary key; "
                    + "everyone will need to sign in again after the server restarts.");
        } else {
            this.secret = configuredSecret.getBytes(StandardCharsets.UTF_8);
        }
    }

    public String createToken(User user, Duration lifetime) {
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", String.valueOf(user.getId()));
        claims.put("username", user.getUsername());
        claims.put("role", user.getRole() == null ? "USER" : user.getRole());
        long now = Instant.now().getEpochSecond();
        claims.put("iat", now);
        claims.put("exp", now + lifetime.getSeconds());
        try {
            String payload = B64.encodeToString(mapper.writeValueAsBytes(claims));
            String unsigned = HEADER + "." + payload;
            return unsigned + "." + B64.encodeToString(sign(unsigned));
        } catch (Exception e) {
            throw new IllegalStateException("Could not create token", e);
        }
    }

    // Returns the user in a valid token, or throws 401 TOKEN_INVALID / TOKEN_EXPIRED.
    public AuthUser parse(String token) {
        String[] parts = token == null ? new String[0] : token.split("\\.");
        if (parts.length != 3 || !HEADER.equals(parts[0])) {
            throw invalid();
        }
        byte[] expected = sign(parts[0] + "." + parts[1]);
        byte[] actual;
        try {
            actual = B64D.decode(parts[2]);
        } catch (IllegalArgumentException e) {
            throw invalid();
        }
        if (!MessageDigest.isEqual(expected, actual)) {
            throw invalid();
        }
        Map<String, Object> claims;
        try {
            claims = mapper.readValue(B64D.decode(parts[1]), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw invalid();
        }
        long exp = ((Number) claims.getOrDefault("exp", 0)).longValue();
        if (exp < Instant.now().getEpochSecond()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "TOKEN_EXPIRED",
                    "Your session has expired. Please sign in again.");
        }
        try {
            Long id = Long.valueOf(String.valueOf(claims.get("sub")));
            return new AuthUser(id, (String) claims.get("username"), (String) claims.get("role"), exp);
        } catch (RuntimeException e) {
            throw invalid();
        }
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "TOKEN_INVALID",
                "Your session is not valid. Please sign in again.");
    }

    private byte[] sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }
}
