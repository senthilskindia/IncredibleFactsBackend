package com.incrediblefacts.controller;

import com.incrediblefacts.dto.AdminUserDto;
import com.incrediblefacts.entity.User;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.repository.FactBookmarkRepository;
import com.incrediblefacts.repository.FactLikeRepository;
import com.incrediblefacts.repository.UserRepository;
import com.incrediblefacts.security.CurrentUser;
import com.incrediblefacts.security.UserStatusCache;
import com.incrediblefacts.service.AuditService;
import com.incrediblefacts.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// Read and manage registered users from the admin portal.
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FactLikeRepository likeRepository;

    @Autowired
    private FactBookmarkRepository bookmarkRepository;

    @Autowired
    private com.incrediblefacts.repository.DailyFactLikeRepository dailyLikeRepository;

    @Autowired
    private com.incrediblefacts.repository.DailyFactBookmarkRepository dailyBookmarkRepository;

    @Autowired
    private AuthService authService;

    @Autowired
    private AuditService auditService;

    @Autowired
    private UserStatusCache userStatusCache;

    private User find(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "This user no longer exists."));
    }

    private static void notSelf(Long id, HttpServletRequest request, String what) {
        if (id.equals(CurrentUser.require(request).id())) {
            throw ApiException.badRequest("CANNOT_CHANGE_SELF", "You can't " + what + " your own admin account here.");
        }
    }

    @GetMapping
    public List<AdminUserDto> getUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .map(AdminUserDto::new)
                .toList();
    }

    @GetMapping("/{id}")
    public AdminUserDto getUser(@PathVariable Long id) {
        return new AdminUserDto(find(id));
    }

    @PostMapping("/{id}/suspend")
    public AdminUserDto suspend(@PathVariable Long id, HttpServletRequest request) {
        notSelf(id, request, "suspend");
        User user = find(id);
        user.setStatus(User.STATUS_SUSPENDED);
        userRepository.save(user);
        userStatusCache.invalidate(id);
        auditService.record(request, "SUSPEND", "USER", id, "Suspended " + user.getUsername() + " (" + user.getEmail() + ")");
        return new AdminUserDto(user);
    }

    @PostMapping("/{id}/reactivate")
    public AdminUserDto reactivate(@PathVariable Long id, HttpServletRequest request) {
        User user = find(id);
        user.setStatus(User.STATUS_ACTIVE);
        userRepository.save(user);
        userStatusCache.invalidate(id);
        auditService.record(request, "REACTIVATE", "USER", id, "Reactivated " + user.getUsername() + " (" + user.getEmail() + ")");
        return new AdminUserDto(user);
    }

    // Emails the user a password reset code (same as "Forgot password").
    @PostMapping("/{id}/send-reset")
    public Map<String, Object> sendReset(@PathVariable Long id, HttpServletRequest request) {
        User user = find(id);
        authService.requestPasswordReset(user.getEmail());
        auditService.record(request, "SEND_RESET", "USER", id, "Sent a password reset code to " + user.getEmail());
        return AuthController.ok("RESET_CODE_SENT", "A reset code was emailed to " + user.getEmail() + ".");
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, HttpServletRequest request) {
        notSelf(id, request, "delete");
        User user = find(id);
        likeRepository.deleteByUserId(id);
        bookmarkRepository.deleteByUserId(id);
        dailyLikeRepository.deleteByUserId(id);
        dailyBookmarkRepository.deleteByUserId(id);
        userRepository.deleteById(id);
        userStatusCache.invalidate(id);
        auditService.record(request, "DELETE", "USER", id, "Deleted user " + user.getUsername() + " (" + user.getEmail() + ")");
        return ResponseEntity.noContent().build();
    }
}
