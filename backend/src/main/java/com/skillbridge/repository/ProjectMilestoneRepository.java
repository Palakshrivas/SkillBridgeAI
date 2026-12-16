package com.skillbridge.repository;

import com.skillbridge.entity.ProjectMilestone;
import com.skillbridge.entity.enums.MilestoneStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProjectMilestoneRepository extends JpaRepository<ProjectMilestone, Long> {
    Optional<ProjectMilestone> findByIdAndProjectStudentProfileId(Long id, Long studentProfileId);
    long countByProjectId(Long projectId);
    long countByProjectIdAndStatus(Long projectId, MilestoneStatus status);
}
