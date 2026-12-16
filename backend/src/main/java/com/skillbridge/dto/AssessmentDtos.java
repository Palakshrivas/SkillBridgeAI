package com.skillbridge.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class AssessmentDtos {

    private AssessmentDtos() {
    }

    public record AssessmentSummary(
            Long id,
            String type,
            String status,
            Instant startedAt,
            Instant completedAt,
            Double theoryScore,
            Double practicalScore,
            Double gapScore,
            int questionCount,
            int answeredCount,
            boolean demo) {
    }

    public record TheoryQuestionDto(
            Long id,
            int orderIndex,
            String prompt,
            List<String> options,
            String skill,
            String skillCategory,
            String difficulty,
            int points,
            String studentAnswer,
            Integer awardedPoints,
            boolean answered) {
    }

    public record PracticalQuestionDto(
            Long id,
            int orderIndex,
            String prompt,
            List<String> rubric,
            String skill,
            String skillCategory,
            String difficulty,
            int points,
            String studentAnswer,
            Integer awardedPoints,
            boolean answered) {
    }

    public record AssessmentDetail(
            AssessmentSummary summary,
            List<TheoryQuestionDto> theoryQuestions,
            List<PracticalQuestionDto> practicalQuestions,
            String gradingNote) {
    }

    public record SubmitAssessmentRequest(
            @NotEmpty(message = "Answers are required") Map<Long, String> answers) {
    }

    public record ResultResponse(
            Long assessmentId,
            String type,
            double theoryScore,
            double practicalScore,
            double gapScore,
            List<String> strongestSkills,
            List<String> weakestSkills,
            List<String> missingIndustrySkills,
            List<String> recommendedExercises,
            List<String> recommendedProjects,
            String roadmapSummary,
            String narrative,
            boolean aiGenerated,
            boolean demo,
            Instant generatedAt,
            int theoryCorrect,
            int theoryTotal,
            int practicalPointsEarned,
            int practicalPointsPossible,
            List<SkillDtos.SkillScoreDto> skillBreakdown) {
    }
}
