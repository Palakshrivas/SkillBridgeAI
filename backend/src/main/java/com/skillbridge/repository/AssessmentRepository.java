package com.skillbridge.repository;

import com.skillbridge.entity.Assessment;
import com.skillbridge.entity.enums.AssessmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {
    List<Assessment> findByStudentProfileIdOrderByStartedAtDesc(Long studentProfileId);
    Optional<Assessment> findFirstByStudentProfileIdAndStatusOrderByStartedAtDesc(Long studentProfileId, AssessmentStatus status);
    Optional<Assessment> findByIdAndStudentProfileId(Long id, Long studentProfileId);
    long countByStatus(AssessmentStatus status);
}
