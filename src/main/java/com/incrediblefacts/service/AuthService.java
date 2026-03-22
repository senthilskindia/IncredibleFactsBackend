package com.incrediblefacts.service;

import com.incrediblefacts.entity.User;
import com.incrediblefacts.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;


import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    public boolean authenticate(String username, String password) {
        Optional<User> userOptional = userRepository.findByUsername(username);
        return userOptional.map(user -> user.getPassword().equals(password)).orElse(false);
    }

    public boolean register(User request) {
        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            return false;
        }

        userRepository.save(request);
        return true;
    }

    public boolean forgotPassword(String email) {
        List<User> users = userRepository.findByEmail(email);

        if (!users.isEmpty()) {
            User user = users.get(0);  // Use the first one found

            String tempPassword = UUID.randomUUID().toString().substring(0, 8);
            user.setPassword(tempPassword);
            userRepository.save(user);

            System.out.println("Temporary password for " + email + " is: " + tempPassword);
            return true;
        }

        return false;
    }

    public boolean deleteUserByEmail(String email) {
        List<User> users = userRepository.findByEmail(email.toLowerCase());
        if (!users.isEmpty()) {
            userRepository.delete(users.get(0));
            return true;
        }
        return false;
    }

    public boolean changePassword(String email, String oldPassword, String newPassword) {
        List<User> users = userRepository.findByEmail(email);

        if (!users.isEmpty()) {
            User user = users.get(0);
            if (user.getPassword().equals(oldPassword)) {
                user.setPassword(newPassword);
                userRepository.save(user);
                return true;
            }
        }

        return false;
    }

}
