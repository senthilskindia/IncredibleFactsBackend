package com.incredibleFacts.service;

import com.incredibleFacts.entity.User;
import com.incredibleFacts.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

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
}
