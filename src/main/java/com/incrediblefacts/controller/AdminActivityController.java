package com.incrediblefacts.controller;

import com.incrediblefacts.entity.AuditLog;
import com.incrediblefacts.repository.AuditLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// The most recent 500 admin actions, newest first.
@RestController
public class AdminActivityController {

    @Autowired
    private AuditLogRepository repository;

    @GetMapping("/api/admin/activity")
    public List<AuditLog> activity() {
        return repository.findTop500ByOrderByCreatedAtDescIdDesc();
    }
}
