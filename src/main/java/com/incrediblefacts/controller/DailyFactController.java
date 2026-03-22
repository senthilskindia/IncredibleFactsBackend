package com.incrediblefacts.controller;

import com.incrediblefacts.entity.DailyFact;
import com.incrediblefacts.repository.DailyFactRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;

@RestController
@RequestMapping("/api/daily-facts")
@CrossOrigin(origins = "http://localhost:3000")
public class DailyFactController {

    @Autowired
    private DailyFactRepository repository;

    @GetMapping
    public List<DailyFact> getAllFacts(@RequestParam(defaultValue = "4") int limit) {
        return repository.findTopN(limit);
    }

    @PostMapping
    public DailyFact createFact(@RequestBody DailyFact fact) {
        return repository.save(fact);
    }

    @PutMapping("/{id}")
    public DailyFact updateFact(@PathVariable Long id, @RequestBody DailyFact updated) {
        DailyFact fact = repository.findById(id).orElseThrow();
        fact.setText(updated.getText());
        return repository.save(fact);
    }

    @DeleteMapping("/{id}")
    public void deleteFact(@PathVariable Long id) {
        repository.deleteById(id);
    }

}
