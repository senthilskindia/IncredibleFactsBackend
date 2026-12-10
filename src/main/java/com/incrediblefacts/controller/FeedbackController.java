package com.incrediblefacts.controller;

import com.incrediblefacts.entity.Feedback;
import com.incrediblefacts.entity.User;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.repository.FeedbackRepository;
import com.incrediblefacts.security.AuthUser;
import com.incrediblefacts.security.CurrentUser;
import com.incrediblefacts.service.AuditService;
import com.incrediblefacts.service.AuthService;
import com.incrediblefacts.validation.Validator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// Feedback and help requests from the app, read in the admin portal.
@RestController
public class FeedbackController {

    public static final List<String> CATEGORIES = List.of("FEEDBACK", "BUG", "IDEA", "HELP");

    @Autowired
    private FeedbackRepository repository;

    @Autowired
    private AuthService authService;

    @Autowired
    private AuditService auditService;

    // Body: {"category", "message", "appVersion", "platform"}
    @PostMapping("/api/feedback")
    public ResponseEntity<Map<String, Object>> send(@RequestBody(required = false) Map<String, String> body,
                                                    HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        Map<String, String> b = body == null ? Map.of() : body;
        String category = b.get("category") == null ? "FEEDBACK" : b.get("category").trim().toUpperCase();
        String message = b.get("message") == null ? null : b.get("message").trim();
        new Validator()
                .oneOf("category", category, CATEGORIES, "Category")
                .required("message", message, "Message")
                .check(message == null || message.length() >= 5, "message", "Please write a little more (at least 5 characters).")
                .maxLength("message", message, 2000, "Message")
                .throwIfInvalid();

        User user = authService.getById(me.id());
        Feedback feedback = new Feedback();
        feedback.setUserId(user.getId());
        feedback.setUsername(user.getUsername());
        feedback.setEmail(user.getEmail());
        feedback.setCategory(category);
        feedback.setMessage(message);
        feedback.setAppVersion(b.get("appVersion"));
        feedback.setPlatform(b.get("platform"));
        repository.save(feedback);
        return ResponseEntity.status(HttpStatus.CREATED).body(AuthController.ok("FEEDBACK_SENT",
                "Thanks! We've received your message."));
    }

    @GetMapping("/api/admin/feedback")
    public List<Feedback> list() {
        return repository.findAllByOrderByCreatedAtDescIdDesc();
    }

    // Body: {"status": "NEW" | "RESOLVED"}
    @PutMapping("/api/admin/feedback/{id}")
    public Feedback update(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body,
                           HttpServletRequest request) {
        Feedback feedback = repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("FEEDBACK_NOT_FOUND", "This message no longer exists."));
        String status = body == null || body.get("status") == null ? "" : body.get("status").trim().toUpperCase();
        new Validator().oneOf("status", status, List.of("NEW", "RESOLVED"), "Status")
                .required("status", status, "Status").throwIfInvalid();
        feedback.setStatus(status);
        Feedback saved = repository.save(feedback);
        auditService.record(request, "UPDATE", "FEEDBACK", id,
                "Marked feedback from " + feedback.getUsername() + " as " + status.toLowerCase());
        return saved;
    }
}
