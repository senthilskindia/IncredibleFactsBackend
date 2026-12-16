package com.incrediblefacts.service;

import com.incrediblefacts.entity.ProfilePhoto;
import com.incrediblefacts.entity.User;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.repository.ProfilePhotoRepository;
import com.incrediblefacts.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

// Profile photos are stored in our own database (table profile_photos) and
// served from GET /api/photos/{id}. Only the signed-in user can change their
// photo; a new photo replaces the old one, and deleting the account deletes it.
@Service
public class ProfilePhotoService {

    public static final long MAX_BYTES = 5L * 1024 * 1024; // 5 MB (the app sends ~150-300 KB)
    public static final String URL_PREFIX = "/api/photos/";
    private static final Pattern ID = Pattern.compile("^[0-9a-f]{32}$");

    @Autowired
    private ProfilePhotoRepository photoRepository;

    @Autowired
    private UserRepository userRepository;

    public User replace(User user, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("PHOTO_MISSING", "Please choose a photo.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw ApiException.badRequest("PHOTO_TOO_LARGE", "Please choose a photo smaller than 5 MB.");
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw ApiException.badRequest("PHOTO_UNREADABLE", "We couldn't read that photo. Please try another one.");
        }
        // Trust the file's contents, not the name or type the phone reports.
        String type = detectType(data);
        if (type == null) {
            throw ApiException.badRequest("PHOTO_TYPE", "Please choose a JPG, PNG or WebP photo.");
        }

        ProfilePhoto photo = new ProfilePhoto();
        photo.setId(UUID.randomUUID().toString().replace("-", ""));
        photo.setUserId(user.getId());
        photo.setType(type);
        photo.setData(data);
        photoRepository.save(photo);
        photoRepository.deleteByUserIdAndIdNot(user.getId(), photo.getId());

        user.setProfileImageUrl(URL_PREFIX + photo.getId());
        return userRepository.save(user);
    }

    public User remove(User user) {
        photoRepository.deleteByUserId(user.getId());
        user.setProfileImageUrl(null);
        return userRepository.save(user);
    }

    public void deleteAllFor(Long userId) {
        photoRepository.deleteByUserId(userId);
    }

    public Optional<ProfilePhoto> find(String id) {
        if (id == null || !ID.matcher(id).matches()) {
            return Optional.empty();
        }
        return photoRepository.findById(id);
    }

    // JPEG, PNG or WebP by their first bytes; anything else is refused.
    static String detectType(byte[] d) {
        if (d == null || d.length < 12) {
            return null;
        }
        if ((d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if ((d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') {
            return "image/png";
        }
        if (d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') {
            return "image/webp";
        }
        return null;
    }
}
