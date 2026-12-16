package com.incrediblefacts.repository;

import com.incrediblefacts.entity.ProfilePhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface ProfilePhotoRepository extends JpaRepository<ProfilePhoto, String> {

    @Transactional
    long deleteByUserId(Long userId);

    // Removes the user's older photos after a new one is saved.
    @Transactional
    long deleteByUserIdAndIdNot(Long userId, String keepId);
}
