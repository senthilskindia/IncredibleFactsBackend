package com.incrediblefacts.service;

import com.incrediblefacts.entity.DailyFact;
import com.incrediblefacts.entity.PushNotificationLog;
import com.incrediblefacts.publishing.Publishing;
import com.incrediblefacts.repository.DailyFactRepository;
import com.incrediblefacts.repository.PushNotificationLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

// Sends the "Fact of the day" push once a day to devices subscribed to the
// daily-fact topic. Time is set by app.push.daily-cron / app.push.daily-zone
// (default 9:00 AM India time). Skipped quietly until Firebase is set up.
@Service
public class DailyFactPushJob {

    private static final Logger log = LoggerFactory.getLogger(DailyFactPushJob.class);
    static final int MAX_BODY = 180;

    private final FcmService fcm;
    private final DailyFactRepository dailyFacts;
    private final PushNotificationLogRepository logs;
    private final boolean enabled;

    public DailyFactPushJob(FcmService fcm, DailyFactRepository dailyFacts, PushNotificationLogRepository logs,
                            @Value("${app.push.daily-enabled:true}") boolean enabled) {
        this.fcm = fcm;
        this.dailyFacts = dailyFacts;
        this.logs = logs;
        this.enabled = enabled;
    }

    @Scheduled(cron = "${app.push.daily-cron:0 0 9 * * *}", zone = "${app.push.daily-zone:Asia/Kolkata}")
    public void sendFactOfTheDay() {
        if (!enabled || !fcm.isConfigured()) {
            return;
        }
        Optional<DailyFact> fact = latestLiveFact();
        if (fact.isEmpty()) {
            log.info("Fact of the day: no published daily fact, nothing sent.");
            return;
        }
        DailyFact f = fact.get();
        String body = shorten(f.getText());
        String link = "incrediblefacts://fact/daily/" + f.getId();

        PushNotificationLog entry = new PushNotificationLog();
        entry.setTitle("Fact of the day");
        entry.setBody(body);
        entry.setLink(link);
        entry.setAudience("Fact of the day subscribers");
        entry.setSentByName("Daily schedule");
        try {
            fcm.sendToTopic(FcmService.TOPIC_DAILY_FACT, "Fact of the day", body, Map.of("link", link));
            entry.setStatus("SENT");
        } catch (RuntimeException e) {
            entry.setStatus("FAILED");
            entry.setError(e.getMessage());
            log.warn("Fact of the day push failed: {}", e.getMessage());
        }
        logs.save(entry);
    }

    Optional<DailyFact> latestLiveFact() {
        return pickLatestLive(dailyFacts.findAllByOrderByDateDescIdDesc());
    }

    // Newest published daily fact dated today or earlier (list is newest first).
    public static Optional<DailyFact> pickLatestLive(java.util.List<DailyFact> newestFirst) {
        return newestFirst.stream()
                .filter(f -> f.getText() != null && !f.getText().isBlank())
                .filter(f -> Publishing.isLive(f.getStatus(), f.getPublishAt()))
                .filter(f -> f.getDate() == null || !f.getDate().isAfter(LocalDateTime.now().toLocalDate()))
                .findFirst();
    }

    static String shorten(String text) {
        String t = text == null ? "" : text.trim().replaceAll("\\s+", " ");
        return t.length() <= MAX_BODY ? t : t.substring(0, MAX_BODY - 1).trim() + "…";
    }
}
