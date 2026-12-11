package com.incrediblefacts.repository;

import com.incrediblefacts.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    List<Feedback> findAllByOrderByCreatedAtDescIdDesc();

    // When an account is deleted its feedback is kept, but without anything
    // that identifies the person.
    @Transactional
    @Modifying
    @Query("update Feedback f set f.userId = null, f.username = null, f.email = null where f.userId = :userId")
    int anonymizeByUserId(@Param("userId") Long userId);
}
