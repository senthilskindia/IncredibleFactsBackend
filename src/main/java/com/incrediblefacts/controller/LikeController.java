package com.incrediblefacts.controller;

import com.incrediblefacts.entity.FactLike;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.entity.DailyFactLike;
import com.incrediblefacts.repository.DailyFactLikeRepository;
import com.incrediblefacts.repository.FactLikeRepository;
import com.incrediblefacts.repository.FactRepository;
import com.incrediblefacts.security.AuthUser;
import com.incrediblefacts.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Likes on topic facts, saved per signed-in user.
@RestController
public class LikeController {

    @Autowired
    private FactLikeRepository likeRepository;

    @Autowired
    private FactRepository factRepository;

    @Autowired
    private DailyFactLikeRepository dailyLikeRepository;

    private Map<String, Object> state(Long factId, boolean liked) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("factId", factId);
        body.put("liked", liked);
        body.put("likeCount", likeRepository.countByFactId(factId));
        return body;
    }

    @PostMapping("/api/facts/{id}/like")
    public Map<String, Object> like(@PathVariable Long id, HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        if (!factRepository.existsById(id)) {
            throw ApiException.notFound("FACT_NOT_FOUND", "This fact no longer exists.");
        }
        if (!likeRepository.existsByUserIdAndFactId(me.id(), id)) {
            FactLike like = new FactLike();
            like.setUserId(me.id());
            like.setFactId(id);
            try {
                likeRepository.save(like);
            } catch (DataIntegrityViolationException alreadyLiked) {
                // Two taps at once: the other request already saved it.
            }
        }
        return state(id, true);
    }

    @DeleteMapping("/api/facts/{id}/like")
    public Map<String, Object> unlike(@PathVariable Long id, HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        likeRepository.deleteByUserIdAndFactId(me.id(), id);
        return state(id, false);
    }

    // Ids of the facts the signed-in user has liked: topic facts (factIds)
    // and daily facts (dailyFactIds).
    @GetMapping("/api/me/likes")
    public Map<String, Object> myLikes(HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        List<Long> ids = likeRepository.findByUserId(me.id()).stream().map(FactLike::getFactId).toList();
        List<Long> daily = dailyLikeRepository.findByUserIdOrderByCreatedAtDesc(me.id()).stream()
                .map(DailyFactLike::getDailyFactId).toList();
        return Map.of("factIds", ids, "dailyFactIds", daily);
    }
}
