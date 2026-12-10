package com.incrediblefacts.publishing;

import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.security.AuthUser;
import jakarta.servlet.http.HttpServletRequest;

import java.time.LocalDateTime;
import java.util.List;

// Draft / published status and scheduled publishing for facts.
//   status null (older rows) counts as PUBLISHED
//   publishAt null means "as soon as it's published"
// The app only sees live items; signed-in admins see everything.
public final class Publishing {

    public static final String DRAFT = "DRAFT";
    public static final String PUBLISHED = "PUBLISHED";
    public static final List<String> STATUSES = List.of(DRAFT, PUBLISHED);

    private Publishing() {
    }

    public static boolean isLive(String status, LocalDateTime publishAt) {
        boolean published = status == null || PUBLISHED.equals(status);
        return published && (publishAt == null || !publishAt.isAfter(LocalDateTime.now()));
    }

    public static String normalize(String status) {
        if (status == null || status.isBlank()) {
            return PUBLISHED;
        }
        String s = status.trim().toUpperCase();
        if (!STATUSES.contains(s)) {
            throw ApiException.badRequest("INVALID_STATUS", "Status must be DRAFT or PUBLISHED.");
        }
        return s;
    }

    // True when the request comes from a signed-in admin (AuthFilter sets it).
    public static boolean isAdmin(HttpServletRequest request) {
        Object user = request.getAttribute(AuthUser.REQUEST_ATTRIBUTE);
        return user instanceof AuthUser a && a.isAdmin();
    }
}
