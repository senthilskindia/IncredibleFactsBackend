package com.incrediblefacts.repository;

import com.incrediblefacts.entity.FactBookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface FactBookmarkRepository extends JpaRepository<FactBookmark, Long> {
    boolean existsByUserIdAndFactId(Long userId, Long factId);
    List<FactBookmark> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Transactional
    long deleteByUserIdAndFactId(Long userId, Long factId);

    @Transactional
    long deleteByFactId(Long factId);

    @Transactional
    long deleteByUserId(Long userId);
}
