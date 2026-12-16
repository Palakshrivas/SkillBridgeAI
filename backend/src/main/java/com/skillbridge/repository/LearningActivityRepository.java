package com.skillbridge.repository;

import com.skillbridge.entity.LearningActivity;
import com.skillbridge.entity.enums.ActivityStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LearningActivityRepository extends JpaRepository<LearningActivity, Long> {
    Optional<LearningActivity> findByIdAndRoadmapStudentProfileId(Long id, Long studentProfileId);
    long countByRoadmapIdAndStatus(Long roadmapId, ActivityStatus status);
    long countByRoadmapId(Long roadmapId);
}
