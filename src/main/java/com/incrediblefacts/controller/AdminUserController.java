package com.incrediblefacts.controller;

import com.incrediblefacts.dto.AdminUserDto;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.repository.FactLikeRepository;
import com.incrediblefacts.repository.UserRepository;
import com.incrediblefacts.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Read and manage registered users from the admin portal.
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FactLikeRepository likeRepository;

    @GetMapping
    public List<AdminUserDto> getUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .map(AdminUserDto::new)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdminUserDto> getUser(@PathVariable Long id) {
        return userRepository.findById(id)
                .map(AdminUserDto::new)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "This user no longer exists."));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, HttpServletRequest request) {
        if (id.equals(CurrentUser.require(request).id())) {
            throw ApiException.badRequest("CANNOT_DELETE_SELF", "You can't delete your own admin account here.");
        }
        if (!userRepository.existsById(id)) {
            throw ApiException.notFound("USER_NOT_FOUND", "This user no longer exists.");
        }
        likeRepository.deleteByUserId(id);
        userRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
