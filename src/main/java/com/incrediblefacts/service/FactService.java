package com.incrediblefacts.service;
import com.incrediblefacts.publishing.Publishing;
import com.incrediblefacts.repository.FactBookmarkRepository;
import com.incrediblefacts.repository.FactLikeRepository;
import com.incrediblefacts.repository.FactRepository;

import com.incrediblefacts.entity.Fact;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.validation.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class FactService {

    @Autowired
    private FactRepository factRepository;

    @Autowired
    private ImageStorageService imageStorageService;

    @Autowired
    private FactLikeRepository likeRepository;

    @Autowired
    private FactBookmarkRepository bookmarkRepository;

    public static boolean isLive(Fact fact) {
        return Publishing.isLive(fact.getStatus(), fact.getPublishAt());
    }

    public List<Fact> getFactsByTopic(String topic) {
        return factRepository.findByTopicIgnoreCase(topic);
    }

    public List<Fact> getAllFacts() {
        return factRepository.findAll();
    }


    public Optional<Fact> getFactById(Long id) {
        return factRepository.findById(id);
    }

    public Optional<Fact> getDailyFact() {
        return factRepository.findFirstByDate(LocalDate.now());
    }

    public static final List<String> TOPICS = List.of(
            "Digital World", "Into the Wild", "Living Planet", "The Science Spot", "Sports Zone");

    // partial = true for updates, where missing fields keep their value.
    private static void validate(Fact fact, boolean partial) {
        if (fact == null) {
            throw ApiException.badRequest("INVALID_REQUEST", "Fact details are missing.");
        }
        Validator v = new Validator();
        if (!partial || fact.getTopic() != null) v.required("topic", fact.getTopic(), "Topic");
        if (!partial || fact.getTitle() != null) v.required("title", fact.getTitle(), "Title");
        if (!partial || fact.getContent() != null) v.required("content", fact.getContent(), "Description");
        v.oneOf("topic", fact.getTopic(), TOPICS, "Topic")
                .maxLength("title", fact.getTitle(), 150, "Title")
                .maxLength("content", fact.getContent(), 5000, "Description")
                .throwIfInvalid();
    }

    public Fact addFact(Fact fact) {
        validate(fact, false);
        fact.setId(null);
        fact.setTitle(fact.getTitle().trim());
        fact.setContent(fact.getContent().trim());
        fact.setImageUrl(null); // images are added with POST /api/facts/{id}/image
        fact.setStatus(Publishing.normalize(fact.getStatus()));
        if (fact.getDate() == null) {
            fact.setDate(LocalDate.now());
        }
        return factRepository.save(fact);
    }

    // Updates topic, title and content of an existing fact.
    public Optional<Fact> updateFact(Long id, Fact updated) {
        validate(updated, true);
        return factRepository.findById(id).map(fact -> {
            if (updated.getTopic() != null) fact.setTopic(updated.getTopic());
            if (updated.getTitle() != null) fact.setTitle(updated.getTitle().trim());
            if (updated.getContent() != null) fact.setContent(updated.getContent().trim());
            if (updated.getStatus() != null) fact.setStatus(Publishing.normalize(updated.getStatus()));
            // The admin portal always sends the schedule; empty = publish immediately.
            fact.setPublishAt(updated.getPublishAt());
            return factRepository.save(fact);
        });
    }

    // Adds or replaces the fact's image; the previous image is deleted.
    public Optional<Fact> setImage(Long id, MultipartFile file) throws IOException {
        Optional<Fact> found = factRepository.findById(id);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Fact fact = found.get();
        String newUrl = imageStorageService.store(file);
        String oldUrl = fact.getImageUrl();
        fact.setImageUrl(newUrl);
        Fact saved = factRepository.save(fact);
        imageStorageService.deleteByUrl(oldUrl);
        return Optional.of(saved);
    }

    public Optional<Fact> removeImage(Long id) {
        return factRepository.findById(id).map(fact -> {
            String oldUrl = fact.getImageUrl();
            fact.setImageUrl(null);
            Fact saved = factRepository.save(fact);
            imageStorageService.deleteByUrl(oldUrl);
            return saved;
        });
    }

    public void deleteFact(Long id) {
        factRepository.findById(id).ifPresent(fact -> imageStorageService.deleteByUrl(fact.getImageUrl()));
        likeRepository.deleteByFactId(id);
        bookmarkRepository.deleteByFactId(id);
        factRepository.deleteById(id);
    }

    // Bulk publish / unpublish. Returns how many facts were changed.
    public int setStatus(List<Long> ids, String status) {
        String s = Publishing.normalize(status);
        int changed = 0;
        for (Fact fact : factRepository.findAllById(ids)) {
            fact.setStatus(s);
            factRepository.save(fact);
            changed++;
        }
        return changed;
    }
}
