package com.incrediblefacts.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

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
