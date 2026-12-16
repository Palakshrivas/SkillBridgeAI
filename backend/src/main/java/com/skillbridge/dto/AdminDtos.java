package com.skillbridge.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record GapStat(String skill, String category, double averageTheory, double averagePractical,
                          double averageGap, int studentsAffected) {
    }

    public record StudentRow(
            Long profileId,
            Long userId,
            String fullName,
            String email,
            String degree,
            String college,
            String branch,
            Integer semester,
            Double cgpa,
            String careerGoal,
            String[] programmingLanguages,
            String[] technicalSkills,
            boolean enabled,
            List<String> roles,
            boolean demo,
            boolean assessed,
            double readinessScore,
            double theoryAverage,
            double practicalAverage,
            Instant createdAt) {
    }

    public record UpdateUserRequest(
            boolean enabled,
            List<String> roles) {
    }

    public record AdminStats(
            long totalUsers,
            long totalStudents,
            long activeStudents,
            long totalAssessments,
            long completedAssessments,
            long totalSubmissions,
            long acceptedSubmissions,
            long totalChallenges,
            long totalProjectsGenerated,
            long totalProjectsEvaluated,
            long totalCodeReviews,
            long totalSimulationsCompleted,
            long totalMentorConversations,
            double averageReadiness,
            List<GapStat> commonGaps,
            List<StudentRow> students,
            boolean demoDataPresent) {
    }

    public record TestCaseInput(
            @Size(max = 20000) String input,
            @NotNull(message = "Expected output is required") @Size(max = 20000) String expectedOutput,
            boolean hidden,
            @Size(max = 500) String explanation) {
    }

    public record ChallengeAdminRequest(
            @NotNull @Size(max = 160) String title,
            @Size(max = 160) String slug,
            @NotNull String description,
            @Size(max = 60) String category,
            String difficulty,
            @Size(max = 40) String primaryLanguage,
            String starterCode,
            String solutionHint,
            Integer points,
            String skill,
            @Size(max = 2000) String inputFormat,
            @Size(max = 2000) String outputFormat,
            List<TestCaseInput> testCases) {
    }

    public record ChallengeRow(
            Long id,
            String title,
            String slug,
            String description,
            String category,
            String difficulty,
            String primaryLanguage,
            int points,
            String skill,
            String inputFormat,
            String outputFormat,
            String starterCode,
            String solutionHint,
            List<TestCaseInput> testCases,
            long submissions) {
    }
}
