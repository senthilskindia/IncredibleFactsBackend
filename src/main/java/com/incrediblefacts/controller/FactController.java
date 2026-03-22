package com.incrediblefacts.controller;

import com.incrediblefacts.entity.Fact;
import com.incrediblefacts.service.FactService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Fact addFact(@RequestBody Fact fact) {
        return factService.addFact(fact);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFact(@PathVariable Long id) {
        factService.deleteFact(id);
        return ResponseEntity.noContent().build();
    }
}
