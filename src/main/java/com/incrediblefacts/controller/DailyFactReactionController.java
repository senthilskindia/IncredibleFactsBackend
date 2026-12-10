package com.incrediblefacts.controller;

import com.incrediblefacts.entity.DailyFact;
import com.incrediblefacts.entity.DailyFactBookmark;
import com.incrediblefacts.entity.DailyFactLike;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.repository.DailyFactBookmarkRepository;
import com.incrediblefacts.repository.DailyFactLikeRepository;
import com.incrediblefacts.repository.DailyFactRepository;
import com.incrediblefacts.security.AuthUser;
import com.incrediblefacts.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

// Like and Save for daily facts ("Today's Facts"), per signed-in user.
@RestController
public class DailyFactReactionController {

    @Autowired
    private DailyFactRepository dailyRepository;

    @Autowired
    private DailyFactLikeRepository likeRepository;

    @Autowired
    private DailyFactBookmarkRepository bookmarkRepository;

    private DailyFact requireLive(Long id) {
        DailyFact fact = dailyRepository.findById(id).orElse(null);
        if (fact == null || !DailyFactController.isLive(fact)) {
            throw ApiException.notFound("FACT_NOT_FOUND", "This fact no longer exists.");
        }
        return fact;
    }

    private Map<String, Object> likeState(Long id, boolean liked) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dailyFactId", id);
        body.put("liked", liked);
        body.put("likeCount", likeRepository.countByDailyFactId(id));
        return body;
    }

    private static Map<String, Object> saveState(Long id, boolean saved) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dailyFactId", id);
        body.put("saved", saved);
        return body;
    }

    @PostMapping("/api/daily-facts/{id}/like")
    public Map<String, Object> like(@PathVariable Long id, HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        requireLive(id);
        if (!likeRepository.existsByUserIdAndDailyFactId(me.id(), id)) {
            DailyFactLike like = new DailyFactLike();
            like.setUserId(me.id());
            like.setDailyFactId(id);
            try {
                likeRepository.save(like);
            } catch (DataIntegrityViolationException alreadyLiked) {
                // Two taps at once: the other request already saved it.
            }
        }
        return likeState(id, true);
    }

    @DeleteMapping("/api/daily-facts/{id}/like")
    public Map<String, Object> unlike(@PathVariable Long id, HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        likeRepository.deleteByUserIdAndDailyFactId(me.id(), id);
        return likeState(id, false);
    }

    @PostMapping("/api/daily-facts/{id}/save")
    public Map<String, Object> save(@PathVariable Long id, HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        requireLive(id);
        if (!bookmarkRepository.existsByUserIdAndDailyFactId(me.id(), id)) {
            DailyFactBookmark bookmark = new DailyFactBookmark();
            bookmark.setUserId(me.id());
            bookmark.setDailyFactId(id);
            try {
                bookmarkRepository.save(bookmark);
            } catch (DataIntegrityViolationException alreadySaved) {
                // Saved by a parallel request.
            }
        }
        return saveState(id, true);
    }

    @DeleteMapping("/api/daily-facts/{id}/save")
    public Map<String, Object> unsave(@PathVariable Long id, HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        bookmarkRepository.deleteByUserIdAndDailyFactId(me.id(), id);
        return saveState(id, false);
    }
}
