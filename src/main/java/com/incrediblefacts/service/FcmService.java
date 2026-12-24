package com.incrediblefacts.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.incrediblefacts.exception.ApiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

// Sends push notifications with Firebase Cloud Messaging (HTTP v1), using
// only the JDK. Needs the Firebase service-account key
// (Firebase console → Project settings → Service accounts → Generate new
// private key), either saved as a file at app.firebase.service-account-file
// or pasted whole into app.firebase.service-account-json (env
// FIREBASE_SERVICE_ACCOUNT_JSON) on hosts without a file system for secrets.
// The app subscribes every device to the "all-users" topic.
@Service
public class FcmService {

    public static final String TOPIC_ALL_USERS = "all-users";
    // Devices that turned on "Fact of the day" (Android; iOS schedules it on the phone).
    public static final String TOPIC_DAILY_FACT = "daily-fact";
    private static final String SCOPE = "https://www.googleapis.com/auth/firebase.messaging";
    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String keyFile;
    private final String keyJson;

    private String cachedToken;
    private long cachedTokenExpiry;

    @Autowired
    public FcmService(@Value("${app.firebase.service-account-file:config/firebase-service-account.json}") String keyFile,
                      @Value("${app.firebase.service-account-json:}") String keyJson) {
        this.keyFile = keyFile;
        this.keyJson = keyJson == null ? "" : keyJson.trim();
    }

    public FcmService(String keyFile) {
        this(keyFile, "");
    }

    public boolean isConfigured() {
        if (!keyJson.isEmpty()) {
            return true;
        }
        return keyFile != null && !keyFile.isBlank() && Files.isRegularFile(Path.of(keyFile));
    }

    // Sends to everyone subscribed to the topic. Returns Firebase's message id.
    public String sendToTopic(String topic, String title, String body, Map<String, String> data) {
        if (!isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "PUSH_NOT_CONFIGURED",
                    "Push notifications aren't set up yet. Add the Firebase service-account key file "
                            + "on the server (see config/secrets.example.properties).");
        }
        try {
            Map<String, Object> account = readAccount();
            String projectId = (String) account.get("project_id");

            Map<String, Object> notification = new LinkedHashMap<>();
            notification.put("title", title);
            notification.put("body", body);
            Map<String, Object> message = new LinkedHashMap<>();
            message.put("topic", topic);
            message.put("notification", notification);
            if (data != null && !data.isEmpty()) {
                message.put("data", data);
            }
            message.put("android", Map.of("priority", "HIGH"));
            String json = mapper.writeValueAsString(Map.of("message", message));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://fcm.googleapis.com/v1/projects/" + projectId + "/messages:send"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + accessToken(account))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new IllegalStateException("Firebase replied " + response.statusCode() + ": " + response.body());
            }
            Map<String, Object> result = mapper.readValue(response.body().getBytes(StandardCharsets.UTF_8),
                    new TypeReference<Map<String, Object>>() {});
            return String.valueOf(result.get("name"));
        } catch (ApiException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Sending was interrupted", e);
        } catch (Exception e) {
            throw new IllegalStateException(e.getMessage() == null ? e.toString() : e.getMessage(), e);
        }
    }

    private Map<String, Object> readAccount() throws Exception {
        byte[] raw = !keyJson.isEmpty()
                ? keyJson.getBytes(StandardCharsets.UTF_8)
                : Files.readAllBytes(Path.of(keyFile));
        return mapper.readValue(raw, new TypeReference<Map<String, Object>>() {});
    }

    // OAuth access token for FCM, from a JWT signed with the service account key.
    private synchronized String accessToken(Map<String, Object> account) throws Exception {
        long now = Instant.now().getEpochSecond();
        if (cachedToken != null && now < cachedTokenExpiry - 60) {
            return cachedToken;
        }
        Base64.Encoder b64 = Base64.getUrlEncoder().withoutPadding();
        String header = b64.encodeToString("{\"alg\":\"RS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("iss", account.get("client_email"));
        claims.put("scope", SCOPE);
        claims.put("aud", TOKEN_URL);
        claims.put("iat", now);
        claims.put("exp", now + 3600);
        String payload = b64.encodeToString(mapper.writeValueAsBytes(claims));
        String unsigned = header + "." + payload;

        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(privateKey((String) account.get("private_key")));
        signer.update(unsigned.getBytes(StandardCharsets.UTF_8));
        String assertion = unsigned + "." + b64.encodeToString(signer.sign());

        String form = "grant_type=" + URLEncoder.encode("urn:ietf:params:oauth:grant-type:jwt-bearer", StandardCharsets.UTF_8)
                + "&assertion=" + URLEncoder.encode(assertion, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(TOKEN_URL))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("Google sign-in for Firebase failed (" + response.statusCode() + "): " + response.body());
        }
        Map<String, Object> result = mapper.readValue(response.body().getBytes(StandardCharsets.UTF_8),
                new TypeReference<Map<String, Object>>() {});
        cachedToken = (String) result.get("access_token");
        cachedTokenExpiry = now + ((Number) result.getOrDefault("expires_in", 3600)).longValue();
        return cachedToken;
    }

    static PrivateKey privateKey(String pem) throws Exception {
        String base64 = pem.replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        byte[] der = Base64.getDecoder().decode(base64);
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
    }
}
