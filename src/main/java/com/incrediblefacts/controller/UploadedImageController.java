package com.incrediblefacts.controller;

import com.incrediblefacts.entity.UploadedImage;
import com.incrediblefacts.repository.UploadedImageRepository; // <-- add this
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/images")
public class UploadedImageController {

    private final UploadedImageRepository uploadedImageRepository;

    public UploadedImageController(UploadedImageRepository uploadedImageRepository) {
        this.uploadedImageRepository = uploadedImageRepository;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadImage(@RequestParam("file") MultipartFile file) {
        try {
            UploadedImage image = new UploadedImage();
            image.setName(file.getOriginalFilename());
            image.setType(file.getContentType());
            image.setData(file.getBytes());
            uploadedImageRepository.save(image);

            return ResponseEntity.ok("Image uploaded successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body("Upload failed: " + e.getMessage());
        }
    }
}
