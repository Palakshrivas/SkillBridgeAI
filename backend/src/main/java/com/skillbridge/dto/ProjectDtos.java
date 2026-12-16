package com.skillbridge.dto;

import com.skillbridge.entity.enums.Difficulty;
import com.skillbridge.entity.enums.MilestoneStatus;
import com.skillbridge.entity.enums.ProjectCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class ProjectDtos {

    private ProjectDtos() {
    }

    public record MilestoneDto(
            Long id,
            int orderIndex,
            String title,
            String description,
            String status,
            int weightPercent,
            Instant completedAt) {
    }

    public record ProjectSummary(
            Long id,
            String title,
            String slug,
            String category,
            String difficulty,
            String status,
            int progressPercent,
            int milestoneCount,
            int completedMilestones,
            boolean template,
            boolean demo,
            boolean aiGenerated,
            Instant createdAt,
            Instant startedAt) {
    }

    public record ProjectDetail(
            Long id,
            String title,
            String slug,
            String category,
            String difficulty,
            String status,
            String problemStatement,
            String businessUseCase,
            List<String> technologies,
            List<String> functionalRequirements,
            List<String> nonFunctionalRequirements,
            List<String> databaseSchema,
            List<String> apiEndpoints,
            List<String> testingRequirements,
            List<String> deploymentRequirements,
            List<String> evaluationCriteria,
            int progressPercent,
            boolean template,
            boolean demo,
            boolean aiGenerated,
            Instant createdAt,
            Instant startedAt,
            List<MilestoneDto> milestones,
            ProjectSubmissionDto latestSubmission,
            List<ProjectSubmissionDto> submissions) {
    }

    public record GenerateProjectRequest(
            ProjectCategory category,
            Difficulty difficulty,
            @Size(max = 300) String careerInterest,
            @Size(max = 10) List<@Size(max = 60) String> preferredTechnologies,
            @Size(max = 600, message = "Idea description is too long") String customIdea) {
    }

    public record UpdateMilestoneRequest(@NotNull(message = "Status is required") MilestoneStatus status) {
    }

    public record ProjectSubmitRequest(
            @NotBlank(message = "GitHub repository link is required")
            @Pattern(regexp = "^https?://.+", message = "GitHub link must start with http:// or https://")
            @Size(max = 500) String githubUrl,
            @Pattern(regexp = "^$|^https?://.+", message = "Documentation link must be a valid URL")
            @Size(max = 500) String documentationUrl,
            @Pattern(regexp = "^$|^https?://.+", message = "Deployment link must be a valid URL")
            @Size(max = 500) String deploymentUrl,
            @Size(max = 4000) String notes) {
    }

    public record ProjectSubmissionDto(
            Long id,
            Long projectId,
            String githubUrl,
            String documentationUrl,
            String deploymentUrl,
            String notes,
            String status,
            String aiFeedback,
            Double aiScore,
            List<RequirementCoverage> requirementCoverage,
            boolean demo,
            Instant submittedAt,
            Instant reviewedAt) {
    }

    public record RequirementCoverage(
            String requirement,
            String status,
            String evidence) {
    }

    public record ProjectEvaluationResponse(
            ProjectSubmissionDto submission,
            double score,
            String feedback,
            List<RequirementCoverage> coverage,
            List<String> actionItems,
            boolean aiGenerated,
            boolean demo,
            String notice) {
    }
}
