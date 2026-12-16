package com.skillbridge.dto;

import java.time.Instant;
import java.util.List;

public final class SkillDtos {

    private SkillDtos() {
    }

    /**
     * Evidence-backed score for one skill.
     * status: NOT_ASSESSED | STRONG | PROFICIENT | DEVELOPING | GAP | WEAK
     */
    public record SkillScoreDto(
            Long skillId,
            String name,
            String category,
            String description,
            double theoryScore,
            double practicalScore,
            double gap,
            int theoryEvidence,
            int practicalEvidence,
            String status) {
    }

    public record SkillGapReport(
            boolean hasEvidence,
            double overallTheory,
            double overallPractical,
            double theoryToPracticeGap,
            List<SkillScoreDto> skills,
            List<SkillScoreDto> strongest,
            List<SkillScoreDto> weakest,
            List<String> missingIndustrySkills,
            List<String> recommendedExercises,
            List<String> recommendedProjects,
            List<String> priorities,
            String narrative,
            boolean narrativeDemo,
            int evidenceCount,
            Instant generatedAt) {
    }

    public record SkillDto(Long id, String name, String category, String description) {
    }

    /** One point of evidence recorded against a student's skill profile. */
    public record EvidenceEvent(String skill, String source, String detail, double score, Instant at, boolean theory) {
    }
}
