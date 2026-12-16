package com.skillbridge.repository;

import com.skillbridge.entity.ProjectSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectSubmissionRepository extends JpaRepository<ProjectSubmission, Long> {
    List<ProjectSubmission> findByProjectIdOrderBySubmittedAtDesc(Long projectId);
    List<ProjectSubmission> findByStudentProfileIdOrderBySubmittedAtDesc(Long studentProfileId);
    Optional<ProjectSubmission> findFirstByProjectIdOrderBySubmittedAtDesc(Long projectId);
    long countByStudentProfileId(Long studentProfileId);
}
