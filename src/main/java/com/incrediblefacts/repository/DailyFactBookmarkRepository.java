package com.incrediblefacts.repository;

import com.incrediblefacts.entity.DailyFactBookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface DailyFactBookmarkRepository extends JpaRepository<DailyFactBookmark, Long> {
    boolean existsByUserIdAndDailyFactId(Long userId, Long dailyFactId);
    List<DailyFactBookmark> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByDailyFactId(Long dailyFactId);

    @Transactional
    long deleteByUserIdAndDailyFactId(Long userId, Long dailyFactId);

    @Transactional
    long deleteByDailyFactId(Long dailyFactId);

    @Transactional
    long deleteByUserId(Long userId);
}
