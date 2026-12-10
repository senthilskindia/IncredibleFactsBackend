package com.incrediblefacts.controller;

import com.incrediblefacts.entity.Fact;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.publishing.Publishing;
import com.incrediblefacts.service.AuditService;
import com.incrediblefacts.service.FactService;
import com.incrediblefacts.service.ImageStorageService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

// Topic facts. The app sees only live (published, not scheduled for later)
// facts; a signed-in admin sees everything, including drafts.
@RestController
@RequestMapping("/api/facts")
public class FactController {

    @Autowired
    private FactService factService;

    @Autowired
    private AuditService auditService;

    private static List<Fact> visible(List<Fact> facts, HttpServletRequest request) {
        if (Publishing.isAdmin(request)) {
            return facts;
        }
        return facts.stream().filter(FactService::isLive).toList();
    }

    private static ApiException notFound() {
        return ApiException.notFound("FACT_NOT_FOUND", "This fact no longer exists.");
    }

    @GetMapping
    public List<Fact> getAllFacts(HttpServletRequest request) {
        return visible(factService.getAllFacts(), request);
    }

    @GetMapping("/topic/{topic}")
    public List<Fact> getFactsByTopic(@PathVariable String topic, HttpServletRequest request) {
        return visible(factService.getFactsByTopic(topic), request);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Fact> getFactById(@PathVariable Long id, HttpServletRequest request) {
        Fact fact = factService.getFactById(id).orElseThrow(FactController::notFound);
        if (!Publishing.isAdmin(request) && !FactService.isLive(fact)) {
            throw notFound();
        }
        return ResponseEntity.ok(fact);
    }

    @PostMapping
    public ResponseEntity<Fact> addFact(@RequestBody(required = false) Fact fact, HttpServletRequest request) {
        Fact saved = factService.addFact(fact);
        auditService.record(request, "CREATE", "TOPIC_FACT", saved.getId(),
                "Added topic fact " + AuditService.quote(saved.getTitle()) + " to " + saved.getTopic()
                        + " (" + saved.getStatus().toLowerCase() + ")");
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Fact> updateFact(@PathVariable Long id, @RequestBody(required = false) Fact fact,
                                           HttpServletRequest request) {
        Fact saved = factService.updateFact(id, fact).orElseThrow(FactController::notFound);
        auditService.record(request, "UPDATE", "TOPIC_FACT", id,
                "Edited topic fact " + AuditService.quote(saved.getTitle()));
        return ResponseEntity.ok(saved);
    }

    // Upload or replace the image of a fact (multipart field "file").
    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadImage(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                                         HttpServletRequest request) {
        try {
            Fact saved = factService.setImage(id, file).orElseThrow(FactController::notFound);
            auditService.record(request, "UPDATE", "TOPIC_FACT", id,
                    "Changed the image of " + AuditService.quote(saved.getTitle()));
            return ResponseEntity.ok(saved);
        } catch (ImageStorageService.InvalidImageException e) {
            throw ApiException.badRequest("INVALID_IMAGE", e.getMessage());
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "IMAGE_UPLOAD_FAILED", "Image upload failed. Please try again.");
        }
    }

    @DeleteMapping("/{id}/image")
    public ResponseEntity<Fact> removeImage(@PathVariable Long id, HttpServletRequest request) {
        Fact saved = factService.removeImage(id).orElseThrow(FactController::notFound);
        auditService.record(request, "UPDATE", "TOPIC_FACT", id,
                "Removed the image of " + AuditService.quote(saved.getTitle()));
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFact(@PathVariable Long id, HttpServletRequest request) {
        Fact fact = factService.getFactById(id).orElseThrow(FactController::notFound);
        factService.deleteFact(id);
        auditService.record(request, "DELETE", "TOPIC_FACT", id,
                "Deleted topic fact " + AuditService.quote(fact.getTitle()));
        return ResponseEntity.noContent().build();
    }
}
