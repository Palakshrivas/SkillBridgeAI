package com.skillbridge.repository;

import com.skillbridge.entity.StudentProfile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {
    /** The user is fetched eagerly so callers outside a transaction (e.g. rate-limit keys) can read the email safely. */
    @EntityGraph(attributePaths = {"user"})
    Optional<StudentProfile> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"user"})
    Optional<StudentProfile> findByUserEmailIgnoreCase(String email);

    List<StudentProfile> findAllByOrderByCreatedAtDesc();
}
