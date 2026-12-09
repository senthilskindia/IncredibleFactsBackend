package com.incrediblefacts.controller;

import com.incrediblefacts.entity.Fact;
import com.incrediblefacts.service.FactService;
import org.springframework.beans.factory.annotation.Autowired;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.service.ImageStorageService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/facts")
public class FactController {

    @Autowired
    private FactService factService;

    @GetMapping
    public List<Fact> getAllFacts() {
        return factService.getAllFacts();
    }

    @GetMapping("/topic/{topic}")
    public List<Fact> getFactsByTopic(@PathVariable String topic) {
        return factService.getFactsByTopic(topic);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Fact> getFactById(@PathVariable Long id) {
        return factService.getFactById(id)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> ApiException.notFound("FACT_NOT_FOUND", "This fact no longer exists."));
    }

    @PostMapping
    public Fact addFact(@RequestBody(required = false) Fact fact) {
        return factService.addFact(fact);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Fact> updateFact(@PathVariable Long id, @RequestBody(required = false) Fact fact) {
        return factService.updateFact(id, fact)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> ApiException.notFound("FACT_NOT_FOUND", "This fact no longer exists."));
    }

    // Upload or replace the image of a fact (multipart field "file").
    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadImage(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        try {
            return factService.setImage(id, file)
                    .<ResponseEntity<?>>map(ResponseEntity::ok)
                    .orElseThrow(() -> ApiException.notFound("FACT_NOT_FOUND", "This fact no longer exists."));
        } catch (ImageStorageService.InvalidImageException e) {
            throw ApiException.badRequest("INVALID_IMAGE", e.getMessage());
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                    "IMAGE_UPLOAD_FAILED", "Image upload failed. Please try again.");
        }
    }

    @DeleteMapping("/{id}/image")
    public ResponseEntity<Fact> removeImage(@PathVariable Long id) {
        return factService.removeImage(id)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> ApiException.notFound("FACT_NOT_FOUND", "This fact no longer exists."));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFact(@PathVariable Long id) {
        if (factService.getFactById(id).isEmpty()) {
            throw ApiException.notFound("FACT_NOT_FOUND", "This fact no longer exists.");
        }
        factService.deleteFact(id);
        return ResponseEntity.noContent().build();
    }
}
