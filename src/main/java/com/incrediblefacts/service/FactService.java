package com.incrediblefacts.service;
import com.incrediblefacts.repository.FactRepository;

import com.incrediblefacts.entity.Fact;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class FactService {

    @Autowired
    private FactRepository factRepository;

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

    public Fact addFact(Fact fact) {
        return factRepository.save(fact);
    }

    public void deleteFact(Long id) {
        factRepository.deleteById(id);
    }
}
