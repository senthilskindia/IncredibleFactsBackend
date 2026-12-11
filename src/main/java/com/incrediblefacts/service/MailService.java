package com.incrediblefacts.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

import java.util.Map;

// Sends emails when SMTP is configured (spring.mail.host etc.). Without it,
// the message is printed in the server log so development still works.
@Service
public class MailService {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String from;

    public MailService(ObjectProvider<JavaMailSender> mailSender,
                       @Value("${app.mail.from:no-reply@incrediblefacts.app}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    public static final String SENDER_NAME = "Incredible Facts";

    // HTML email with a plain-text copy (for text-only mail apps) and images
    // sent inside the email (referenced as cid:<name> in the HTML), so they
    // show without the reader having to allow external images.
    //   images: content id -> classpath file, e.g. "logo" -> "email/logo.png"
    public boolean sendHtml(String to, String subject, String html, String text, Map<String, String> images) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            System.out.println("[mail not configured] To: " + to + " | " + subject + "\n" + text);
            return false;
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, "UTF-8");
            helper.setFrom(from, SENDER_NAME);
            helper.setReplyTo(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(text, html);
            if (images != null) {
                for (Map.Entry<String, String> image : images.entrySet()) {
                    helper.addInline(image.getKey(), new ClassPathResource(image.getValue()), "image/png");
                }
            }
            sender.send(message);
            return true;
        } catch (Exception e) {
            System.out.println("[mail failed: " + e.getMessage() + "] To: " + to + " | " + subject);
            return false;
        }
    }

    // Returns true when the email was handed to the mail server.
    public boolean send(String to, String subject, String text) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            System.out.println("[mail not configured] To: " + to + " | " + subject + "\n" + text);
            return false;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(text);
            sender.send(message);
            return true;
        } catch (RuntimeException e) {
            System.out.println("[mail failed: " + e.getMessage() + "] To: " + to + " | " + subject + "\n" + text);
            return false;
        }
    }
}
