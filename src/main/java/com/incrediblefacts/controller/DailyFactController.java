package com.incrediblefacts.controller;

import com.incrediblefacts.entity.DailyFact;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.publishing.Publishing;
import com.incrediblefacts.repository.DailyFactRepository;
import com.incrediblefacts.service.AuditService;
import com.incrediblefacts.service.ImageStorageService;
import com.incrediblefacts.validation.Validator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

// Daily facts ("Today's Facts" in the app). The app gets the newest live
// facts; admins see drafts and scheduled facts too.
@RestController
@RequestMapping("/api/daily-facts")
public class DailyFactController {

    @Autowired
    private DailyFactRepository repository;

    @Autowired
    private AuditService auditService;

    @Autowired
    private com.incrediblefacts.repository.DailyFactLikeRepository likeRepository;

    @Autowired
    private com.incrediblefacts.repository.DailyFactBookmarkRepository bookmarkRepository;

    @Autowired
    private ImageStorageService imageStorageService;

    public static boolean isLive(DailyFact fact) {
        return Publishing.isLive(fact.getStatus(), fact.getPublishAt());
    }

    private static void validate(DailyFact fact) {
        if (fact == null) {
            throw ApiException.badRequest("INVALID_REQUEST", "Fact details are missing.");
        }
        new Validator()
                .required("text", fact.getText(), "Fact text")
                .maxLength("text", fact.getText(), 500, "Fact text")
                .maxLength("description", fact.getDescription(), 5000, "Description")
                .throwIfInvalid();
    }

    private static String trimOrNull(String value) {
        return Validator.isBlank(value) ? null : value.trim();
    }

    private static ApiException notFound() {
        return ApiException.notFound("FACT_NOT_FOUND", "This daily fact no longer exists.");
    }

    @GetMapping
    public List<DailyFact> getAllFacts(@RequestParam(defaultValue = "4") int limit, HttpServletRequest request) {
        if (limit < 1 || limit > 500) {
            throw ApiException.badRequest("INVALID_PARAMETER", "limit must be between 1 and 500.");
        }
        boolean admin = Publishing.isAdmin(request);
        return repository.findAllByOrderByDateDescIdDesc().stream()
                .filter(f -> admin || isLive(f))
                .limit(limit)
                .toList();
    }

    @GetMapping("/{id}")
    public DailyFact getFact(@PathVariable Long id, HttpServletRequest request) {
        DailyFact fact = repository.findById(id).orElseThrow(DailyFactController::notFound);
        if (!Publishing.isAdmin(request) && !isLive(fact)) {
            throw notFound();
        }
        return fact;
    }

    @PostMapping
    public ResponseEntity<DailyFact> createFact(@RequestBody(required = false) DailyFact fact,
                                                HttpServletRequest request) {
        validate(fact);
        fact.setId(null);
        fact.setText(fact.getText().trim());
        fact.setDescription(trimOrNull(fact.getDescription()));
        fact.setStatus(Publishing.normalize(fact.getStatus()));
        fact.setImageUrl(null); // images are added with POST /api/daily-facts/{id}/image
        DailyFact saved = repository.save(fact);
        auditService.record(request, "CREATE", "DAILY_FACT", saved.getId(),
                "Added daily fact " + AuditService.quote(saved.getText()) + " (" + saved.getStatus().toLowerCase() + ")");
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    public DailyFact updateFact(@PathVariable Long id, @RequestBody(required = false) DailyFact updated,
                                HttpServletRequest request) {
        validate(updated);
        DailyFact fact = repository.findById(id).orElseThrow(DailyFactController::notFound);
        fact.setText(updated.getText().trim());
        fact.setDescription(trimOrNull(updated.getDescription()));
        if (updated.getStatus() != null) {
            fact.setStatus(Publishing.normalize(updated.getStatus()));
        }
        fact.setPublishAt(updated.getPublishAt());
        DailyFact saved = repository.save(fact);
        auditService.record(request, "UPDATE", "DAILY_FACT", id, "Edited daily fact " + AuditService.quote(saved.getText()));
        return saved;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFact(@PathVariable Long id, HttpServletRequest request) {
        DailyFact fact = repository.findById(id).orElseThrow(DailyFactController::notFound);
        likeRepository.deleteByDailyFactId(id);
        bookmarkRepository.deleteByDailyFactId(id);
        repository.deleteById(id);
        imageStorageService.deleteByUrl(fact.getImageUrl());
        auditService.record(request, "DELETE", "DAILY_FACT", id, "Deleted daily fact " + AuditService.quote(fact.getText()));
        return ResponseEntity.noContent().build();
    }

    // Upload or replace the fact's picture (multipart field "file"). The old picture is deleted.
    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DailyFact uploadImage(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                                 HttpServletRequest request) {
        DailyFact fact = repository.findById(id).orElseThrow(DailyFactController::notFound);
        String newUrl = imageStorageService.storeForApi(file);
        String oldUrl = fact.getImageUrl();
        fact.setImageUrl(newUrl);
        DailyFact saved = repository.save(fact);
        imageStorageService.deleteByUrl(oldUrl);
        auditService.record(request, "UPDATE", "DAILY_FACT", id,
                "Changed the picture of daily fact " + AuditService.quote(saved.getText()));
        return saved;
    }

    @DeleteMapping("/{id}/image")
    public DailyFact removeImage(@PathVariable Long id, HttpServletRequest request) {
        DailyFact fact = repository.findById(id).orElseThrow(DailyFactController::notFound);
        String oldUrl = fact.getImageUrl();
        fact.setImageUrl(null);
        DailyFact saved = repository.save(fact);
        imageStorageService.deleteByUrl(oldUrl);
        auditService.record(request, "UPDATE", "DAILY_FACT", id,
                "Removed the picture of daily fact " + AuditService.quote(saved.getText()));
        return saved;
    }
}
