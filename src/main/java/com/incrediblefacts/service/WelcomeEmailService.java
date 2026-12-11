package com.incrediblefacts.service;

import com.incrediblefacts.entity.DailyFact;
import com.incrediblefacts.entity.User;
import com.incrediblefacts.repository.DailyFactRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

// Sends the welcome email after someone creates an account.
// Runs in the background, so signing up never waits for (or fails because
// of) the mail server.
@Service
public class WelcomeEmailService {

    static final String SUBJECT_PREFIX = "Welcome to Incredible Facts, ";
    static final String FALLBACK_FACT = "Octopuses have three hearts and blue blood. Two hearts pump blood "
            + "to the gills, and the third pumps it to the rest of the body.";
    static final Map<String, String> IMAGES = new LinkedHashMap<>();

    static {
        IMAGES.put("logo", "email/logo.png");
        IMAGES.put("icon-bulb", "email/icon-bulb.png");
        IMAGES.put("icon-compass", "email/icon-compass.png");
        IMAGES.put("icon-bookmark", "email/icon-bookmark.png");
        IMAGES.put("icon-bell", "email/icon-bell.png");
    }

    private final MailService mailService;
    private final DailyFactRepository dailyFacts;
    private final String publicUrl;
    private final boolean enabled;

    public WelcomeEmailService(MailService mailService, DailyFactRepository dailyFacts,
                               @Value("${app.public-url:}") String publicUrl,
                               @Value("${app.mail.welcome-enabled:true}") boolean enabled) {
        this.mailService = mailService;
        this.dailyFacts = dailyFacts;
        this.publicUrl = publicUrl == null ? "" : publicUrl.trim().replaceAll("/+$", "");
        this.enabled = enabled;
    }

    @Async
    public void sendWelcome(User user) {
        if (!enabled || user == null || user.getEmail() == null || user.getEmail().isBlank()) {
            return;
        }
        try {
            Map<String, String> values = values(user, latestFactText());
            String html = fill(read("email/welcome-email.html"), values, true);
            String text = fill(read("email/welcome-email.txt"), values, false);
            mailService.sendHtml(user.getEmail(), SUBJECT_PREFIX + values.get("name"), html, text, IMAGES);
        } catch (Exception e) {
            System.out.println("[welcome email not sent: " + e.getMessage() + "] To: " + user.getEmail());
        }
    }

    String latestFactText() {
        try {
            return DailyFactPushJob.pickLatestLive(dailyFacts.findAllByOrderByDateDescIdDesc())
                    .map(DailyFact::getText)
                    .map(String::trim)
                    .orElse(FALLBACK_FACT);
        } catch (RuntimeException e) {
            return FALLBACK_FACT;
        }
    }

    // Name shown in the greeting: profile name, else username.
    static String displayName(User user) {
        String name = user.getFullName();
        if (name == null || name.isBlank()) {
            name = user.getUsername();
        }
        return name == null || name.isBlank() ? "there" : name.trim();
    }

    Map<String, String> values(User user, String fact) {
        Map<String, String> v = new LinkedHashMap<>();
        v.put("name", displayName(user));
        v.put("username", user.getUsername() == null ? "" : user.getUsername());
        v.put("email", user.getEmail());
        v.put("fact", fact);
        v.put("openLink", publicUrl.isEmpty() ? "" : publicUrl + "/open");
        return v;
    }

    // Replaces {{key}}; values are escaped in the HTML version.
    static String fill(String template, Map<String, String> values, boolean html) {
        String link = values.getOrDefault("openLink", "");
        String out = template;
        if (html) {
            out = out.replace("{{button}}", link.isEmpty() ? "" : buttonHtml(link));
        } else {
            out = out.replace("{{buttonText}}", link.isEmpty() ? "" : "\nOpen Incredible Facts: " + link + "\n");
        }
        for (Map.Entry<String, String> e : values.entrySet()) {
            String value = e.getValue() == null ? "" : e.getValue();
            out = out.replace("{{" + e.getKey() + "}}", html ? escape(value) : value);
        }
        return out;
    }

    static String buttonHtml(String link) {
        return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" "
                + "style=\"margin:0 0 24px 0;\"><tr><td align=\"center\">"
                + "<a href=\"" + escape(link) + "\" style=\"display:inline-block;background-color:#355C7D;"
                + "color:#FFFFFF;font-size:15px;font-weight:bold;text-decoration:none;padding:12px 28px;"
                + "border-radius:10px;\">Open Incredible Facts</a></td></tr></table>";
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    static String read(String path) throws IOException {
        try (InputStream in = new ClassPathResource(path).getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
