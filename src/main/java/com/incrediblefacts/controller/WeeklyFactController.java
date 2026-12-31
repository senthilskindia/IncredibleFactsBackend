package com.incrediblefacts.controller;

import com.incrediblefacts.entity.WeeklyFactSet;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.publishing.Publishing;
import com.incrediblefacts.repository.WeeklyFactSetRepository;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Weekly fact sets (up to 5 facts each). Previously stored in Firebase.
@RestController
@RequestMapping("/api/weekly-facts")
public class WeeklyFactController {

    public static final int MAX_FACTS = 5;

    @Autowired
    private WeeklyFactSetRepository repository;

    @Autowired
    private AuditService auditService;

    @Autowired
    private ImageStorageService imageStorageService;

    public static boolean isLive(WeeklyFactSet set) {
        return Publishing.isLive(set.getStatus(), set.getPublishAt());
    }

    private static List<String> cleanFacts(List<String> facts) {
        List<String> out = new ArrayList<>();
        if (facts != null) {
            for (String f : facts) {
                if (!Validator.isBlank(f)) {
                    out.add(f.trim());
                }
            }
        }
        return out;
    }

    private static void validate(WeeklyFactSet set, List<String> facts) {
        new Validator()
                .check(!facts.isEmpty(), "facts", "Add at least one fact.")
                .check(facts.size() <= MAX_FACTS, "facts", "A weekly set can have up to " + MAX_FACTS + " facts.")
                .check(facts.stream().allMatch(f -> f.length() <= 500), "facts", "Each fact must be 500 characters or fewer.")
                .maxLength("title", set.getTitle(), 120, "Title")
                .throwIfInvalid();
    }

    private static ApiException notFound() {
        return ApiException.notFound("WEEKLY_SET_NOT_FOUND", "This weekly set no longer exists.");
    }

    @GetMapping
    public List<WeeklyFactSet> list(@RequestParam(defaultValue = "10") int limit, HttpServletRequest request) {
        if (limit < 1 || limit > 500) {
            throw ApiException.badRequest("INVALID_PARAMETER", "limit must be between 1 and 500.");
        }
        boolean admin = Publishing.isAdmin(request);
        return repository.findAllByOrderByCreatedAtDescIdDesc().stream()
                .filter(s -> admin || isLive(s))
                .limit(limit)
                .toList();
    }

    @GetMapping("/{id}")
    public WeeklyFactSet get(@PathVariable Long id, HttpServletRequest request) {
        WeeklyFactSet set = repository.findById(id).orElseThrow(WeeklyFactController::notFound);
        if (!Publishing.isAdmin(request) && !isLive(set)) {
            throw notFound();
        }
        return set;
    }

    @PostMapping
    public ResponseEntity<WeeklyFactSet> create(@RequestBody(required = false) WeeklyFactSet body,
                                                HttpServletRequest request) {
        if (body == null) {
            throw ApiException.badRequest("INVALID_REQUEST", "Weekly set details are missing.");
        }
        List<String> facts = cleanFacts(body.getFacts());
        validate(body, facts);
        WeeklyFactSet set = new WeeklyFactSet();
        set.setTitle(Validator.isBlank(body.getTitle()) ? null : body.getTitle().trim());
        set.setWeekStart(body.getWeekStart());
        set.setFacts(facts);
        set.setStatus(Publishing.normalize(body.getStatus()));
        set.setPublishAt(body.getPublishAt());
        WeeklyFactSet saved = repository.save(set);
        auditService.record(request, "CREATE", "WEEKLY_SET", saved.getId(),
                "Added a weekly set with " + facts.size() + " facts (" + saved.getStatus().toLowerCase() + ")");
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    public WeeklyFactSet update(@PathVariable Long id, @RequestBody(required = false) WeeklyFactSet body,
                                HttpServletRequest request) {
        if (body == null) {
            throw ApiException.badRequest("INVALID_REQUEST", "Weekly set details are missing.");
        }
        WeeklyFactSet set = repository.findById(id).orElseThrow(WeeklyFactController::notFound);
        List<String> facts = cleanFacts(body.getFacts());
        validate(body, facts);
        set.setTitle(Validator.isBlank(body.getTitle()) ? null : body.getTitle().trim());
        set.setWeekStart(body.getWeekStart());
        set.setFacts(facts);
        if (body.getStatus() != null) {
            set.setStatus(Publishing.normalize(body.getStatus()));
        }
        set.setPublishAt(body.getPublishAt());
        WeeklyFactSet saved = repository.save(set);
        auditService.record(request, "UPDATE", "WEEKLY_SET", id, "Edited weekly set #" + id);
        return saved;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        WeeklyFactSet set = repository.findById(id).orElseThrow(WeeklyFactController::notFound);
        repository.deleteById(id);
        imageStorageService.deleteByUrl(set.getImageUrl());
        auditService.record(request, "DELETE", "WEEKLY_SET", id, "Deleted weekly set #" + id);
        return ResponseEntity.noContent().build();
    }

    // Upload or replace the set's picture (one per set, multipart field "file").
    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public WeeklyFactSet uploadImage(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                                     HttpServletRequest request) {
        WeeklyFactSet set = repository.findById(id).orElseThrow(WeeklyFactController::notFound);
        String newUrl = imageStorageService.storeForApi(file);
        String oldUrl = set.getImageUrl();
        set.setImageUrl(newUrl);
        WeeklyFactSet saved = repository.save(set);
        imageStorageService.deleteByUrl(oldUrl);
        auditService.record(request, "UPDATE", "WEEKLY_SET", id, "Changed the picture of weekly set #" + id);
        return saved;
    }

    @DeleteMapping("/{id}/image")
    public WeeklyFactSet removeImage(@PathVariable Long id, HttpServletRequest request) {
        WeeklyFactSet set = repository.findById(id).orElseThrow(WeeklyFactController::notFound);
        String oldUrl = set.getImageUrl();
        set.setImageUrl(null);
        WeeklyFactSet saved = repository.save(set);
        imageStorageService.deleteByUrl(oldUrl);
        auditService.record(request, "UPDATE", "WEEKLY_SET", id, "Removed the picture of weekly set #" + id);
        return saved;
    }

    // One-time import of sets from Firebase (sent by the admin portal).
    // Body: [{"sourceId": "...", "facts": ["..."], "date": "2025-06-27T10:00:00Z"}]
    // Sets whose sourceId was already imported are skipped.
    @PostMapping("/import")
    public Map<String, Object> importSets(@RequestBody(required = false) List<Map<String, Object>> items,
                                          HttpServletRequest request) {
        int imported = 0;
        int skipped = 0;
        if (items != null) {
            for (Map<String, Object> item : items) {
                String sourceId = item.get("sourceId") == null ? null : String.valueOf(item.get("sourceId"));
                List<String> facts = new ArrayList<>();
                if (item.get("facts") instanceof List<?> list) {
                    for (Object o : list) {
                        if (o != null) {
                            facts.add(String.valueOf(o));
                        }
                    }
                }
                facts = cleanFacts(facts);
                if (sourceId == null || facts.isEmpty() || repository.existsBySourceId(sourceId)) {
                    skipped++;
                    continue;
                }
                WeeklyFactSet set = new WeeklyFactSet();
                set.setSourceId(sourceId);
                set.setFacts(facts.size() > MAX_FACTS ? facts.subList(0, MAX_FACTS) : facts);
                set.setStatus(Publishing.PUBLISHED);
                LocalDateTime created = parseDate(item.get("date"));
                if (created != null) {
                    set.setCreatedAt(created);
                    set.setWeekStart(created.toLocalDate());
                }
                repository.save(set);
                imported++;
            }
        }
        if (imported > 0) {
            auditService.record(request, "IMPORT", "WEEKLY_SET", null, "Imported " + imported + " weekly sets from Firebase");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("imported", imported);
        result.put("skipped", skipped);
        result.put("message", imported == 0 ? "Nothing new to import." : "Imported " + imported + " weekly sets.");
        return result;
    }

    private static LocalDateTime parseDate(Object value) {
        if (value == null) {
            return null;
        }
        String s = String.valueOf(value);
        try {
            // Firebase sends UTC; store it in the app's time zone.
            return OffsetDateTime.parse(s).atZoneSameInstant(java.time.ZoneId.systemDefault()).toLocalDateTime();
        } catch (RuntimeException e) {
            try {
                return LocalDateTime.parse(s);
            } catch (RuntimeException e2) {
                try {
                    return LocalDate.parse(s.length() >= 10 ? s.substring(0, 10) : s).atStartOfDay();
                } catch (RuntimeException e3) {
                    return null;
                }
            }
        }
    }
}
