package com.skillbridge.repository;

import com.skillbridge.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByStudentProfileIdOrderByCreatedAtDesc(Long studentProfileId);
    List<Project> findByTemplateTrueOrderByIdAsc();
    Optional<Project> findByIdAndStudentProfileId(Long id, Long studentProfileId);
    Optional<Project> findBySlug(String slug);
    long countByStudentProfileId(Long studentProfileId);
    long countByStudentProfileIdAndStatus(Long studentProfileId, com.skillbridge.entity.enums.ProjectStatus status);
}
