package com.incrediblefacts.service;

import com.incrediblefacts.entity.UploadedImage;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.repository.UploadedImageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;

// Stores images in the UploadImages table and turns them into URLs that
// clients can load from GET /api/images/{id}.
@Service
public class ImageStorageService {

    public static final long MAX_BYTES = 5L * 1024 * 1024; // 5 MB
    public static final Set<String> ALLOWED_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp", "image/gif");
    private static final String URL_PREFIX = "/api/images/";

    @Autowired
    private UploadedImageRepository repository;

    public static class InvalidImageException extends RuntimeException {
        public InvalidImageException(String message) {
            super(message);
        }
    }

    public String store(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new InvalidImageException("No image was uploaded.");
        }
        String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        if (!ALLOWED_TYPES.contains(type)) {
            throw new InvalidImageException("Only JPG, PNG, WebP or GIF images are allowed.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new InvalidImageException("Image must be 5 MB or smaller.");
        }

        UploadedImage image = new UploadedImage();
        image.setName(file.getOriginalFilename());
        image.setType(type);
        image.setData(file.getBytes());
        UploadedImage saved = repository.save(image);
        return URL_PREFIX + saved.getId();
    }

    // store() for controllers: bad files become a 400 with a clear message,
    // anything else a 500 "Image upload failed".
    public String storeForApi(MultipartFile file) {
        try {
            return store(file);
        } catch (InvalidImageException e) {
            throw ApiException.badRequest("INVALID_IMAGE", e.getMessage());
        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "IMAGE_UPLOAD_FAILED", "Image upload failed. Please try again.");
        }
    }

    public Optional<UploadedImage> find(Long id) {
        return repository.findById(id);
    }

    // Deletes the image behind a URL created by store(). Ignores other URLs.
    public void deleteByUrl(String url) {
        if (url == null || !url.startsWith(URL_PREFIX)) {
            return;
        }
        try {
            Long id = Long.valueOf(url.substring(URL_PREFIX.length()));
            if (repository.existsById(id)) {
                repository.deleteById(id);
            }
        } catch (NumberFormatException ignored) {
            // Not one of ours.
        }
    }
}
