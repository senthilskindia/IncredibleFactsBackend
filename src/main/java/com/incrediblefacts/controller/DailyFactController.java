package com.incrediblefacts.controller;

import com.incrediblefacts.entity.DailyFact;
import com.incrediblefacts.exception.ApiException;
import com.incrediblefacts.repository.DailyFactRepository;
import com.incrediblefacts.validation.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/daily-facts")
@CrossOrigin(origins = "*")
public class DailyFactController {

    @Autowired
    private DailyFactRepository repository;

    private static void validate(DailyFact fact) {
        if (fact == null) {
            throw ApiException.badRequest("INVALID_REQUEST", "Fact details are missing.");
        }
        new Validator()
                .required("text", fact.getText(), "Fact text")
                .maxLength("text", fact.getText(), 500, "Fact text")
                .maxLength("description", fact.getDescription(), 5000, "Description")
                .throwIfInvalid();
    }

    private static String trimOrNull(String value) {
        return Validator.isBlank(value) ? null : value.trim();
    }

    @GetMapping
    public List<DailyFact> getAllFacts(@RequestParam(defaultValue = "4") int limit) {
        if (limit < 1 || limit > 100) {
            throw ApiException.badRequest("INVALID_PARAMETER", "limit must be between 1 and 100.");
        }
        return repository.findTopN(limit);
    }

    @PostMapping
    public ResponseEntity<DailyFact> createFact(@RequestBody(required = false) DailyFact fact) {
        validate(fact);
        fact.setText(fact.getText().trim());
        fact.setDescription(trimOrNull(fact.getDescription()));
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(fact));
    }

    @PutMapping("/{id}")
    public DailyFact updateFact(@PathVariable Long id, @RequestBody(required = false) DailyFact updated) {
        validate(updated);
        DailyFact fact = repository.findById(id).orElseThrow(() ->
                ApiException.notFound("FACT_NOT_FOUND", "This daily fact no longer exists."));
        fact.setText(updated.getText().trim());
        fact.setDescription(trimOrNull(updated.getDescription()));
        return repository.save(fact);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFact(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            throw ApiException.notFound("FACT_NOT_FOUND", "This daily fact no longer exists.");
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
