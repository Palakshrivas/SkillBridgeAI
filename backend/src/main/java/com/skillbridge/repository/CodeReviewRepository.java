package com.skillbridge.repository;

import com.skillbridge.entity.CodeReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CodeReviewRepository extends JpaRepository<CodeReview, Long> {
    List<CodeReview> findByStudentProfileIdOrderByCreatedAtDesc(Long studentProfileId);
    Optional<CodeReview> findByIdAndStudentProfileId(Long id, Long studentProfileId);
    long countByStudentProfileId(Long studentProfileId);
}
