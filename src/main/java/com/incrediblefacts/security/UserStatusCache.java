package com.incrediblefacts.security;

import com.incrediblefacts.repository.UserRepository;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Answers "is this user suspended?" for AuthFilter without a database query
// on every request (cached for 30 seconds; cleared when an admin changes it).
@Component
public class UserStatusCache {

    private static final long TTL_MS = 30_000;

    private record Entry(boolean suspended, long at) {
    }

    private final UserRepository userRepository;
    private final Map<Long, Entry> cache = new ConcurrentHashMap<>();

    public UserStatusCache(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public boolean isSuspended(Long userId) {
        Entry e = cache.get(userId);
        long now = System.currentTimeMillis();
        if (e == null || now - e.at() > TTL_MS) {
            boolean suspended = userRepository.findById(userId).map(u -> u.isSuspended()).orElse(false);
            e = new Entry(suspended, now);
            cache.put(userId, e);
        }
        return e.suspended();
    }

    public void invalidate(Long userId) {
        cache.remove(userId);
    }
}
