package com.incrediblefacts.controller;

import com.incrediblefacts.entity.PushNotificationLog;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.repository.PushNotificationLogRepository;
import com.incrediblefacts.security.AuthUser;
import com.incrediblefacts.security.CurrentUser;
import com.incrediblefacts.service.AuditService;
import com.incrediblefacts.service.FcmService;
import com.incrediblefacts.validation.Validator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Send a push notification to every app user and see past messages.
@RestController
@RequestMapping("/api/admin/notifications")
public class AdminNotificationController {

    @Autowired
    private FcmService fcmService;

    @Autowired
    private PushNotificationLogRepository logRepository;

    @Autowired
    private AuditService auditService;

    @GetMapping
    public Map<String, Object> history() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("configured", fcmService.isConfigured());
        body.put("items", logRepository.findTop100ByOrderBySentAtDescIdDesc());
        return body;
    }

    // Body: {"title", "body", "link" (optional app link, e.g. incrediblefacts://fact/topic/12)}
    @PostMapping
    public PushNotificationLog send(@RequestBody(required = false) Map<String, String> request,
                                    HttpServletRequest http) {
        Map<String, String> b = request == null ? Map.of() : request;
        String title = b.get("title") == null ? null : b.get("title").trim();
        String text = b.get("body") == null ? null : b.get("body").trim();
        String link = b.get("link") == null || b.get("link").isBlank() ? null : b.get("link").trim();
        new Validator()
                .required("title", title, "Title").maxLength("title", title, 65, "Title")
                .required("body", text, "Message").maxLength("body", text, 240, "Message")
                .check(link == null || link.startsWith("incrediblefacts://"), "link",
                        "Links must start with incrediblefacts://")
                .throwIfInvalid();

        AuthUser me = CurrentUser.require(http);
        PushNotificationLog log = new PushNotificationLog();
        log.setTitle(title);
        log.setBody(text);
        log.setLink(link);
        log.setAudience("All users");
        log.setSentById(me.id());
        log.setSentByName(me.username());

        try {
            fcmService.sendToTopic(FcmService.TOPIC_ALL_USERS, title, text,
                    link == null ? Map.of() : Map.of("link", link));
            log.setStatus("SENT");
        } catch (ApiException e) {
            throw e; // not configured: nothing was attempted, so nothing to record
        } catch (RuntimeException e) {
            log.setStatus("FAILED");
            log.setError(e.getMessage());
            logRepository.save(log);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "PUSH_FAILED",
                    "Firebase didn't accept the notification: " + e.getMessage());
        }
        PushNotificationLog saved = logRepository.save(log);
        auditService.record(http, "SEND", "NOTIFICATION", saved.getId(),
                "Sent notification " + AuditService.quote(title) + " to all users");
        return saved;
    }
}
