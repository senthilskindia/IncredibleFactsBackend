package com.incrediblefacts.controller;

import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.service.ImageStorageService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.concurrent.TimeUnit;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/images")
public class UploadedImageController {

    private final ImageStorageService imageStorageService;

    public UploadedImageController(ImageStorageService imageStorageService) {
        this.imageStorageService = imageStorageService;
    }

    // Upload a standalone image. Returns {"url": "/api/images/{id}"}.
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadImage(@RequestParam("file") MultipartFile file) {
        try {
            String url = imageStorageService.store(file);
            return ResponseEntity.ok(Map.of("url", url));
        } catch (ImageStorageService.InvalidImageException e) {
            throw ApiException.badRequest("INVALID_IMAGE", e.getMessage());
        } catch (java.io.IOException e) {
            e.printStackTrace();
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                    "IMAGE_UPLOAD_FAILED", "Image upload failed. Please try again.");
        }
    }

    // Serve an image. Image ids never change content, so clients may cache it.
    @GetMapping("/{id}")
    public ResponseEntity<byte[]> getImage(@PathVariable Long id) {
        return imageStorageService.find(id)
                .map(image -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(
                                image.getType() == null ? "application/octet-stream" : image.getType()))
                        .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
                        .body(image.getData()))
                .orElse(ResponseEntity.notFound().build());
    }
}
