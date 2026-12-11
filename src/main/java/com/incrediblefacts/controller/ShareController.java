package com.incrediblefacts.controller;

import com.incrediblefacts.entity.DailyFact;
import com.incrediblefacts.entity.Fact;
import com.incrediblefacts.repository.DailyFactRepository;
import com.incrediblefacts.repository.FactRepository;
import com.incrediblefacts.service.FactService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// Public page behind shared links: shows the fact and an "Open in the app"
// button (incrediblefacts://fact/<kind>/<id>), which the app handles.
@RestController
public class ShareController {

    @Autowired
    private FactRepository factRepository;

    @Autowired
    private DailyFactRepository dailyRepository;

    private final String storeUrl;

    public ShareController(@Value("${app.store-url:}") String storeUrl) {
        this.storeUrl = storeUrl;
    }

    @GetMapping("/share/topic/{id}")
    public ResponseEntity<String> topic(@PathVariable Long id) {
        Fact fact = factRepository.findById(id).filter(FactService::isLive).orElse(null);
        if (fact == null) {
            return page(HttpStatus.NOT_FOUND, "Fact not found", "This fact is no longer available.", null, null);
        }
        return page(HttpStatus.OK, fact.getTitle(), fact.getContent(), fact.getTopic(), "incrediblefacts://fact/topic/" + id);
    }

    @GetMapping("/share/daily/{id}")
    public ResponseEntity<String> daily(@PathVariable Long id) {
        DailyFact fact = dailyRepository.findById(id).filter(DailyFactController::isLive).orElse(null);
        if (fact == null) {
            return page(HttpStatus.NOT_FOUND, "Fact not found", "This fact is no longer available.", null, null);
        }
        return page(HttpStatus.OK, "Did you know?", fact.getText()
                + (fact.getDescription() == null ? "" : "\n\n" + fact.getDescription()), "Today's fact",
                "incrediblefacts://fact/daily/" + id);
    }

    // "Open Incredible Facts" button in emails: opens the app on a phone
    // that has it, otherwise shows where to get it.
    @GetMapping("/open")
    public ResponseEntity<String> open() {
        return page(HttpStatus.OK, "Open Incredible Facts",
                "Tap the button to open the app on your phone.", null, "incrediblefacts://home");
    }

    static String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private ResponseEntity<String> page(HttpStatus status, String title, String body, String label, String appLink) {
        String paragraphs = escape(body).replace("\n\n", "</p><p>").replace("\n", "<br>");
        String description = escape(body.length() > 160 ? body.substring(0, 157) + "…" : body);
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"utf-8\">")
                .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
                .append("<title>").append(escape(title)).append(" · Incredible Facts</title>")
                .append("<meta property=\"og:title\" content=\"").append(escape(title)).append("\">")
                .append("<meta property=\"og:description\" content=\"").append(description).append("\">")
                .append("<style>body{margin:0;font-family:-apple-system,Segoe UI,Roboto,sans-serif;background:#F5F7FA;color:#1E293B}")
                .append(".wrap{max-width:560px;margin:0 auto;padding:32px 20px}")
                .append(".brand{color:#355C7D;font-weight:700;letter-spacing:.2em;font-size:12px;text-transform:uppercase}")
                .append(".card{background:#fff;border-radius:18px;padding:24px;margin-top:16px;box-shadow:0 4px 18px rgba(30,58,95,.1)}")
                .append(".label{display:inline-block;background:#EAF1F8;color:#355C7D;font-size:12px;font-weight:600;padding:4px 10px;border-radius:999px}")
                .append("h1{color:#1E3A5F;font-size:22px;margin:12px 0}p{line-height:1.6;color:#4A5568}")
                .append(".btn{display:block;text-align:center;background:#355C7D;color:#fff;text-decoration:none;font-weight:600;padding:14px;border-radius:12px;margin-top:20px}")
                .append(".muted{color:#4D6F8E;font-size:13px;text-align:center;margin-top:12px}</style></head><body><div class=\"wrap\">")
                .append("<div class=\"brand\">Incredible Facts</div><div class=\"card\">");
        if (label != null) {
            html.append("<span class=\"label\">").append(escape(label)).append("</span>");
        }
        html.append("<h1>").append(escape(title)).append("</h1><p>").append(paragraphs).append("</p>");
        if (appLink != null) {
            html.append("<a class=\"btn\" href=\"").append(escape(appLink)).append("\">Open in the app</a>");
            if (storeUrl != null && !storeUrl.isBlank()) {
                html.append("<p class=\"muted\">Don't have the app? <a href=\"").append(escape(storeUrl))
                        .append("\">Get Incredible Facts</a></p>");
            }
        }
        html.append("</div></div></body></html>");
        return ResponseEntity.status(status).contentType(MediaType.TEXT_HTML).body(html.toString());
    }
}
