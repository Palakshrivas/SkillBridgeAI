package com.skillbridge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class SimulationDtos {

    private SimulationDtos() {
    }

    public record StepDto(int index, String title, String instruction, String hint, List<String> keyPoints) {
    }

    public record ScenarioDto(
            Long id,
            String title,
            String scenarioType,
            String difficulty,
            String description,
            List<StepDto> steps,
            String expectedOutcome,
            String status,
            String submittedAnswer,
            Double score,
            String feedback,
            boolean demo,
            Instant startedAt,
            Instant completedAt) {
    }

    public record SubmitScenarioRequest(
            @NotBlank(message = "Your response is required") @Size(max = 12000, message = "Response is too long") String answer) {
    }

    public record SimulationResult(
            Long simulationId,
            double score,
            boolean passed,
            List<StepCoverage> stepCoverage,
            String feedback,
            List<String> improvements,
            Instant completedAt) {
    }

    public record StepCoverage(String title, boolean covered, List<String> matchedKeyPoints, List<String> missedKeyPoints) {
    }
}
