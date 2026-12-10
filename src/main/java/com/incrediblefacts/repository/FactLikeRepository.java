package com.incrediblefacts.repository;

import com.incrediblefacts.entity.FactLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface FactLikeRepository extends JpaRepository<FactLike, Long> {
    boolean existsByUserIdAndFactId(Long userId, Long factId);
    List<FactLike> findByUserId(Long userId);
    long countByFactId(Long factId);

    @Transactional
    long deleteByUserIdAndFactId(Long userId, Long factId);

    @Transactional
    long deleteByFactId(Long factId);

    @Transactional
    long deleteByUserId(Long userId);
}
