package com.incrediblefacts.repository;

import com.incrediblefacts.entity.PushNotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PushNotificationLogRepository extends JpaRepository<PushNotificationLog, Long> {
    List<PushNotificationLog> findTop100ByOrderBySentAtDescIdDesc();
}
