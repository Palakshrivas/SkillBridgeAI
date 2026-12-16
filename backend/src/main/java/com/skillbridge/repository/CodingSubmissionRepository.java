package com.skillbridge.repository;

import com.skillbridge.entity.CodingSubmission;
import com.skillbridge.entity.enums.SubmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CodingSubmissionRepository extends JpaRepository<CodingSubmission, Long> {
    List<CodingSubmission> findByStudentProfileIdOrderBySubmittedAtDesc(Long studentProfileId);
    List<CodingSubmission> findTop20ByStudentProfileIdOrderBySubmittedAtDesc(Long studentProfileId);
    List<CodingSubmission> findByStudentProfileIdAndChallengeIdOrderBySubmittedAtDesc(Long studentProfileId, Long challengeId);
    long countByStudentProfileId(Long studentProfileId);
    long countByChallengeId(Long challengeId);
    long countByStudentProfileIdAndStatus(Long studentProfileId, SubmissionStatus status);
    long countByStudentProfileIdAndChallengeIdAndStatus(Long studentProfileId, Long challengeId, SubmissionStatus status);
}
