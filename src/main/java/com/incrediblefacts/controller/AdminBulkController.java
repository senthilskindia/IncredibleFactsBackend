package com.incrediblefacts.controller;

import com.incrediblefacts.entity.DailyFact;
import com.incrediblefacts.entity.WeeklyFactSet;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.publishing.Publishing;
import com.incrediblefacts.repository.DailyFactRepository;
import com.incrediblefacts.repository.WeeklyFactSetRepository;
import com.incrediblefacts.service.AuditService;
import com.incrediblefacts.service.FactService;
import com.incrediblefacts.service.ImageStorageService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Bulk actions on many items at once: delete, publish or unpublish.
// Body: {"action": "delete" | "publish" | "unpublish", "ids": [1, 2, 3]}
@RestController
@RequestMapping("/api/admin/bulk")
public class AdminBulkController {

    public static final int MAX_IDS = 200;

    @Autowired
    private FactService factService;

    @Autowired
    private DailyFactRepository dailyRepository;

    @Autowired
    private com.incrediblefacts.repository.DailyFactLikeRepository dailyLikeRepository;

    @Autowired
    private com.incrediblefacts.repository.DailyFactBookmarkRepository dailyBookmarkRepository;

    @Autowired
    private WeeklyFactSetRepository weeklyRepository;

    @Autowired
    private AuditService auditService;

    @Autowired
    private ImageStorageService imageStorageService;

    private static List<Long> ids(Map<String, Object> body) {
        List<Long> ids = new ArrayList<>();
        if (body != null && body.get("ids") instanceof List<?> list) {
            for (Object o : list) {
                try {
                    ids.add(Long.valueOf(String.valueOf(o)));
                } catch (NumberFormatException ignored) {
                    // skip non-numeric ids
                }
            }
        }
        if (ids.isEmpty()) {
            throw ApiException.badRequest("NOTHING_SELECTED", "Select at least one item.");
        }
        if (ids.size() > MAX_IDS) {
            throw ApiException.badRequest("TOO_MANY_SELECTED", "Select up to " + MAX_IDS + " items at a time.");
        }
        return ids;
    }

    private static String action(Map<String, Object> body) {
        String action = body == null || body.get("action") == null ? "" : String.valueOf(body.get("action")).toLowerCase();
        if (!List.of("delete", "publish", "unpublish").contains(action)) {
            throw ApiException.badRequest("INVALID_ACTION", "Action must be delete, publish or unpublish.");
        }
        return action;
    }

    private static String statusFor(String action) {
        return "publish".equals(action) ? Publishing.PUBLISHED : Publishing.DRAFT;
    }

    private Map<String, Object> done(HttpServletRequest request, String action, String type, String label, int count) {
        auditService.record(request, action.toUpperCase(), type, null,
                (action.equals("delete") ? "Deleted " : action.equals("publish") ? "Published " : "Unpublished ")
                        + count + " " + label + (count == 1 ? "" : "s"));
        return Map.of("count", count, "message",
                count + " " + label + (count == 1 ? "" : "s") + " " + (action.equals("delete") ? "deleted" : action + "ed") + ".");
    }

    @PostMapping("/topic-facts")
    public Map<String, Object> topicFacts(@RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        String action = action(body);
        List<Long> ids = ids(body);
        int count = 0;
        if (action.equals("delete")) {
            for (Long id : ids) {
                if (factService.getFactById(id).isPresent()) {
                    factService.deleteFact(id);
                    count++;
                }
            }
        } else {
            count = factService.setStatus(ids, statusFor(action));
        }
        return done(request, action, "TOPIC_FACT", "topic fact", count);
    }

    @PostMapping("/daily-facts")
    public Map<String, Object> dailyFacts(@RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        String action = action(body);
        int count = 0;
        for (DailyFact fact : dailyRepository.findAllById(ids(body))) {
            if (action.equals("delete")) {
                dailyLikeRepository.deleteByDailyFactId(fact.getId());
                dailyBookmarkRepository.deleteByDailyFactId(fact.getId());
                dailyRepository.deleteById(fact.getId());
                imageStorageService.deleteByUrl(fact.getImageUrl());
            } else {
                fact.setStatus(statusFor(action));
                dailyRepository.save(fact);
            }
            count++;
        }
        return done(request, action, "DAILY_FACT", "daily fact", count);
    }

    @PostMapping("/weekly-facts")
    public Map<String, Object> weeklyFacts(@RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        String action = action(body);
        int count = 0;
        for (WeeklyFactSet set : weeklyRepository.findAllById(ids(body))) {
            if (action.equals("delete")) {
                weeklyRepository.deleteById(set.getId());
                imageStorageService.deleteByUrl(set.getImageUrl());
            } else {
                set.setStatus(statusFor(action));
                weeklyRepository.save(set);
            }
            count++;
        }
        return done(request, action, "WEEKLY_SET", "weekly set", count);
    }
}
