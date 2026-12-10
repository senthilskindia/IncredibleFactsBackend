package com.incrediblefacts.config;

import com.incrediblefacts.entity.User;
import com.incrediblefacts.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Arrays;

// On startup, gives the ADMIN role to existing accounts listed in
// app.admin.emails (comma separated). They sign in to the admin portal with
// their normal password. No default admin password exists.
@Component
public class AdminBootstrap implements CommandLineRunner {

    private final UserRepository userRepository;
    private final String adminEmails;

    public AdminBootstrap(UserRepository userRepository, @Value("${app.admin.emails:}") String adminEmails) {
        this.userRepository = userRepository;
        this.adminEmails = adminEmails;
    }

    @Override
    public void run(String... args) {
        Arrays.stream(adminEmails.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .forEach(email -> userRepository.findFirstByEmailIgnoreCase(email).ifPresentOrElse(user -> {
                    if (!user.isAdmin()) {
                        user.setRole(User.ROLE_ADMIN);
                        userRepository.save(user);
                        System.out.println("Admin access granted to " + email);
                    }
                }, () -> System.out.println("WARNING: app.admin.emails lists " + email
                        + " but no account with that email exists yet.")));
    }
}
