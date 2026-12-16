package com.skillbridge.repository;

import com.skillbridge.entity.LearningRoadmap;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LearningRoadmapRepository extends JpaRepository<LearningRoadmap, Long> {
    Optional<LearningRoadmap> findFirstByStudentProfileIdAndActiveTrueOrderByGeneratedAtDesc(Long studentProfileId);
    List<LearningRoadmap> findByStudentProfileIdOrderByGeneratedAtDesc(Long studentProfileId);
}
