package com.incrediblefacts.repository;

import com.incrediblefacts.entity.WeeklyFactSet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WeeklyFactSetRepository extends JpaRepository<WeeklyFactSet, Long> {
    List<WeeklyFactSet> findAllByOrderByCreatedAtDescIdDesc();
    boolean existsBySourceId(String sourceId);
}
