package com.incrediblefacts.service;

import com.incrediblefacts.entity.UploadedImage;
import com.incrediblefacts.repository.UploadedImageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class UploadedImageService {

    @Autowired
    private UploadedImageRepository repository;

    public UploadedImage store(MultipartFile file) throws IOException {
        UploadedImage image = new UploadedImage();
        image.setName(file.getOriginalFilename());
        image.setType(file.getContentType());
        image.setData(file.getBytes());
        return repository.save(image);
    }

    public UploadedImage getFile(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("File not found with id " + id));
    }
}
