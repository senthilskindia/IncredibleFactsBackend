package com.incrediblefacts.controller;

import com.incrediblefacts.entity.DailyFact;
import com.incrediblefacts.entity.DailyFactBookmark;
import com.incrediblefacts.entity.Fact;
import com.incrediblefacts.entity.FactBookmark;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.repository.DailyFactBookmarkRepository;
import com.incrediblefacts.repository.DailyFactRepository;
import com.incrediblefacts.repository.FactBookmarkRepository;
import com.incrediblefacts.repository.FactRepository;
import com.incrediblefacts.security.AuthUser;
import com.incrediblefacts.security.CurrentUser;
import com.incrediblefacts.service.FactService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// "Saved" facts per signed-in user.
@RestController
public class BookmarkController {

    @Autowired
    private FactBookmarkRepository bookmarkRepository;

    @Autowired
    private FactRepository factRepository;

    @Autowired
    private DailyFactBookmarkRepository dailyBookmarkRepository;

    @Autowired
    private DailyFactRepository dailyRepository;

    private static Map<String, Object> state(Long factId, boolean saved) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("factId", factId);
        body.put("saved", saved);
        return body;
    }

    @PostMapping("/api/facts/{id}/save")
    public Map<String, Object> save(@PathVariable Long id, HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        Fact fact = factRepository.findById(id).orElse(null);
        if (fact == null || !FactService.isLive(fact)) {
            throw ApiException.notFound("FACT_NOT_FOUND", "This fact no longer exists.");
        }
        if (!bookmarkRepository.existsByUserIdAndFactId(me.id(), id)) {
            FactBookmark bookmark = new FactBookmark();
            bookmark.setUserId(me.id());
            bookmark.setFactId(id);
            try {
                bookmarkRepository.save(bookmark);
            } catch (DataIntegrityViolationException alreadySaved) {
                // Saved by a parallel request.
            }
        }
        return state(id, true);
    }

    @DeleteMapping("/api/facts/{id}/save")
    public Map<String, Object> unsave(@PathVariable Long id, HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        bookmarkRepository.deleteByUserIdAndFactId(me.id(), id);
        return state(id, false);
    }

    // The signed-in user's saved facts, newest saved first. Facts that were
    // deleted or unpublished are left out.
    @GetMapping("/api/me/saved")
    public List<Fact> mySaved(HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        List<Fact> facts = new ArrayList<>();
        for (FactBookmark b : bookmarkRepository.findByUserIdOrderByCreatedAtDesc(me.id())) {
            Optional<Fact> fact = factRepository.findById(b.getFactId());
            if (fact.isPresent() && FactService.isLive(fact.get())) {
                facts.add(fact.get());
            }
        }
        return facts;
    }

    // Just the ids, for showing the bookmark icon state: topic facts
    // (factIds) and daily facts (dailyFactIds).
    @GetMapping("/api/me/saved/ids")
    public Map<String, Object> mySavedIds(HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        return Map.of(
                "factIds", bookmarkRepository.findByUserIdOrderByCreatedAtDesc(me.id())
                        .stream().map(FactBookmark::getFactId).toList(),
                "dailyFactIds", dailyBookmarkRepository.findByUserIdOrderByCreatedAtDesc(me.id())
                        .stream().map(DailyFactBookmark::getDailyFactId).toList());
    }

    // Everything the user saved, topic and daily facts together, newest
    // saved first: [{kind: "topic"|"daily", savedAt, fact}]. Facts that were
    // deleted or unpublished are left out.
    @GetMapping("/api/me/saved/all")
    public List<Map<String, Object>> mySavedAll(HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        List<Map<String, Object>> items = new ArrayList<>();
        for (FactBookmark b : bookmarkRepository.findByUserIdOrderByCreatedAtDesc(me.id())) {
            factRepository.findById(b.getFactId()).filter(FactService::isLive)
                    .ifPresent(f -> items.add(item("topic", b.getCreatedAt(), f)));
        }
        for (DailyFactBookmark b : dailyBookmarkRepository.findByUserIdOrderByCreatedAtDesc(me.id())) {
            dailyRepository.findById(b.getDailyFactId()).filter(DailyFactController::isLive)
                    .ifPresent(f -> items.add(item("daily", b.getCreatedAt(), f)));
        }
        items.sort((a, c) -> compareDesc((java.time.LocalDateTime) a.get("savedAt"),
                (java.time.LocalDateTime) c.get("savedAt")));
        return items;
    }

    private static Map<String, Object> item(String kind, java.time.LocalDateTime savedAt, Object fact) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("kind", kind);
        m.put("savedAt", savedAt);
        m.put("fact", fact);
        return m;
    }

    static int compareDesc(java.time.LocalDateTime a, java.time.LocalDateTime b) {
        if (a == null && b == null) return 0;
        if (a == null) return 1;
        if (b == null) return -1;
        return b.compareTo(a);
    }
}
