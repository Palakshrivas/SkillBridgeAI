package com.skillbridge.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class ProgressDtos {

    private ProgressDtos() {
    }

    public record DimensionDetail(
            String key,
            String label,
            double weight,
            double score,
            String evidenceSummary,
            int evidenceCount) {
    }

    public record ReadinessHistoryPoint(
            String label,
            double score,
            Instant at) {
    }

    public record ReadinessResponse(
            boolean hasEvidence,
            double overall,
            String level,
            List<DimensionDetail> dimensions,
            Map<String, Double> weights,
            List<String> strengths,
            List<String> weaknesses,
            List<String> recommendedActions,
            List<ReadinessHistoryPoint> history,
            Instant generatedAt) {
    }

    public record ProgressReportDto(
            Long id,
            String periodLabel,
            double readinessScore,
            double codingScore,
            double problemSolvingScore,
            double projectScore,
            double debuggingScore,
            double databaseApiScore,
            double workflowScore,
            double communicationScore,
            List<String> strengths,
            List<String> weaknesses,
            List<String> recommendedActions,
            Map<String, Double> skillSnapshot,
            Instant generatedAt) {
    }

    public record WeightsRequest(Map<String, Double> weights) {
    }

    public record GenerateReportRequest(@jakarta.validation.constraints.Size(max = 120) String label) {
    }
}
