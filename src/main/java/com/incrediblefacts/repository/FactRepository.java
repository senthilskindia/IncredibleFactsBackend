package com.incrediblefacts.repository;

import com.incrediblefacts.entity.Fact;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate; // ✅ Required import
import java.util.List;
import java.util.Optional;

public interface FactRepository extends JpaRepository<Fact, Long> {
    List<Fact> findByTopicIgnoreCase(String topic);
    Optional<Fact> findFirstByDate(LocalDate date);
}

