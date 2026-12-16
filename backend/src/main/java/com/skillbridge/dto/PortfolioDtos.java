package com.skillbridge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class PortfolioDtos {

    private PortfolioDtos() {
    }

    public record PortfolioUpdateRequest(
            @NotBlank(message = "Headline is required") @Size(max = 200) String headline,
            @Size(max = 3000) String about,
            @Size(max = 120) String githubUsername,
            @Pattern(regexp = "^$|^https?://.+", message = "LinkedIn URL must be a valid URL") @Size(max = 300) String linkedinUrl,
            boolean publicVisible,
            boolean showEmail,
            boolean showProjects,
            boolean showScores) {
    }

    public record PortfolioProject(
            Long id,
            String title,
            String category,
            String difficulty,
            String status,
            int progressPercent,
            String githubUrl,
            String deploymentUrl,
            Double evaluationScore,
            boolean completed) {
    }

    public record PortfolioAchievement(
            String title,
            String description,
            String date,
            String type) {
    }

    public record AssessmentRecord(
            Long id,
            String type,
            double theoryScore,
            double practicalScore,
            double gapScore,
            Instant completedAt) {
    }

    public record PortfolioResponse(
            String slug,
            String fullName,
            String email,
            String degree,
            String college,
            String branch,
            Integer semester,
            Double cgpa,
            String careerGoal,
            List<String> programmingLanguages,
            List<String> technicalSkills,
            String headline,
            String about,
            String githubUsername,
            String linkedinUrl,
            boolean publicVisible,
            boolean showEmail,
            boolean showProjects,
            boolean showScores,
            boolean demo,
            double readinessScore,
            List<SkillDtos.SkillScoreDto> verifiedCompetencies,
            List<PortfolioProject> projects,
            List<PortfolioAchievement> achievements,
            List<AssessmentRecord> assessments,
            String publicUrl,
            Instant updatedAt) {
    }
}
