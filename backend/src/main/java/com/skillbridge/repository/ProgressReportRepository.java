package com.skillbridge.repository;

import com.skillbridge.entity.ProgressReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProgressReportRepository extends JpaRepository<ProgressReport, Long> {
    List<ProgressReport> findByStudentProfileIdOrderByGeneratedAtDesc(Long studentProfileId);
    Optional<ProgressReport> findFirstByStudentProfileIdOrderByGeneratedAtDesc(Long studentProfileId);
    long countByStudentProfileId(Long studentProfileId);
}
