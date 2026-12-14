package com.incrediblefacts.controller;

import com.incrediblefacts.security.AuthUser;
import com.incrediblefacts.security.CurrentUser;
import com.incrediblefacts.service.AuthService;
import com.incrediblefacts.service.ProfilePhotoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.concurrent.TimeUnit;

// Profile photos. Changing a photo needs the user's sign-in (/api/me/** is
// signed-in only); showing one only needs its random address.
@RestController
public class ProfilePhotoController {

    private final AuthService authService;
    private final ProfilePhotoService photoService;

    public ProfilePhotoController(AuthService authService, ProfilePhotoService photoService) {
        this.authService = authService;
        this.photoService = photoService;
    }

    // Multipart field "file". Returns the updated user (with its new profileImage).
    @PostMapping(value = "/api/me/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> upload(@RequestParam(value = "file", required = false) MultipartFile file,
                                      HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        Map<String, Object> response = AuthController.ok("PHOTO_UPDATED", "Your profile photo has been updated.");
        response.put("user", AuthController.publicUser(photoService.replace(authService.getById(me.id()), file)));
        return response;
    }

    @DeleteMapping("/api/me/photo")
    public Map<String, Object> remove(HttpServletRequest request) {
        AuthUser me = CurrentUser.require(request);
        Map<String, Object> response = AuthController.ok("PHOTO_REMOVED", "Your profile photo has been removed.");
        response.put("user", AuthController.publicUser(photoService.remove(authService.getById(me.id()))));
        return response;
    }

    // A photo's address changes whenever it is replaced, so it can be cached for long.
    @GetMapping("/api/photos/{id}")
    public ResponseEntity<byte[]> show(@PathVariable String id) {
        return photoService.find(id)
                .map(photo -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(photo.getType()))
                        .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
                        .header("X-Content-Type-Options", "nosniff")
                        .body(photo.getData()))
                .orElse(ResponseEntity.notFound().build());
    }
}
