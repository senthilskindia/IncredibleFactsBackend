package com.incrediblefacts.service;

import com.incrediblefacts.entity.AuditLog;
import com.incrediblefacts.repository.AuditLogRepository;
import com.incrediblefacts.security.AuthUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

// Records admin actions for the portal's Activity page. Never fails the
// request it is recording.
@Service
public class AuditService {

    @Autowired
    private AuditLogRepository repository;

    public void record(HttpServletRequest request, String action, String targetType, Object targetId, String summary) {
        try {
            AuditLog log = new AuditLog();
            Object user = request == null ? null : request.getAttribute(AuthUser.REQUEST_ATTRIBUTE);
            if (user instanceof AuthUser a) {
                log.setActorId(a.id());
                log.setActorName(a.username());
            }
            log.setAction(action);
            log.setTargetType(targetType);
            log.setTargetId(targetId == null ? null : String.valueOf(targetId));
            log.setSummary(summary == null ? null : (summary.length() > 1000 ? summary.substring(0, 1000) : summary));
            repository.save(log);
        } catch (RuntimeException e) {
            System.out.println("Could not record activity: " + e.getMessage());
        }
    }

    public static String quote(String text) {
        if (text == null) {
            return "";
        }
        String t = text.trim();
        return "“" + (t.length() > 60 ? t.substring(0, 57) + "…" : t) + "”";
    }
}
