package com.skillbridge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class CodingDtos {

    private CodingDtos() {
    }

    public record ChallengeSummary(
            Long id,
            String slug,
            String title,
            String difficulty,
            String category,
            int points,
            String primaryLanguage,
            String skill,
            String skillCategory,
            boolean solved,
            int attempts) {
    }

    public record TestCaseDto(int orderIndex, String input, String expectedOutput, boolean hidden, String explanation) {
    }

    public record ChallengeDetail(
            ChallengeSummary summary,
            String description,
            String inputFormat,
            String outputFormat,
            String starterCode,
            String solutionHint,
            List<TestCaseDto> sampleTestCases,
            int hiddenTestCount,
            int totalTestCases,
            List<String> languages) {
    }

    public record RunRequest(
            @NotBlank(message = "Language is required") String language,
            @NotBlank(message = "Code is required") @Size(max = 60000, message = "Code is too long") String code,
            @Size(max = 20000, message = "Custom input is too long") String customInput) {
    }

    public record RunResponse(
            String status,
            String statusLabel,
            String stdout,
            String stderr,
            String compileOutput,
            Long timeMs,
            Long memoryKb,
            boolean demo,
            String message) {
    }

    public record TestCaseResultDto(
            int orderIndex,
            boolean hidden,
            boolean passed,
            String input,
            String expectedOutput,
            String actualOutput,
            String statusLabel,
            Long timeMs,
            String stderr,
            String compileOutput) {
    }

    public record SubmissionDto(
            Long id,
            Long challengeId,
            String challengeTitle,
            String language,
            String status,
            int passedTests,
            int totalTests,
            Long executionTimeMs,
            Long memoryKb,
            String stdout,
            String stderr,
            String compilerOutput,
            String failureMessage,
            String sourceCode,
            boolean demo,
            Instant submittedAt) {
    }

    public record SubmissionResult(
            SubmissionDto submission,
            List<TestCaseResultDto> tests,
            boolean accepted,
            String message,
            boolean demo) {
    }
}
