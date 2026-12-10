package com.incrediblefacts.repository;

import com.incrediblefacts.entity.DailyFact;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DailyFactRepository extends JpaRepository<DailyFact, Long> {
    @Query(value = "SELECT * FROM daily_fact ORDER BY date DESC LIMIT ?1", nativeQuery = true)
    List<DailyFact> findTopN(int limit);

    // Newest first (by fact date, then newest added).
    List<DailyFact> findAllByOrderByDateDescIdDesc();
}
