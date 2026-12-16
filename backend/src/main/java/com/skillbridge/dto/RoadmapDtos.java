package com.skillbridge.dto;

import com.skillbridge.entity.enums.ActivityStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class RoadmapDtos {

    private RoadmapDtos() {
    }

    public record ActivityDto(
            Long id,
            int weekNumber,
            String title,
            String description,
            String type,
            String status,
            String skill,
            String skillCategory,
            Double estimatedHours,
            String resourceUrl,
            Instant completedAt) {
    }

    public record WeekGroup(
            int weekNumber,
            String theme,
            int totalActivities,
            int completedActivities,
            List<ActivityDto> activities) {
    }

    public record RoadmapDto(
            Long id,
            String title,
            String summary,
            int targetWeeks,
            boolean active,
            Instant generatedAt,
            boolean demo,
            int progressPercent,
            int totalActivities,
            int completedActivities,
            List<WeekGroup> weeks,
            List<ActivityDto> activities) {
    }

    public record UpdateActivityRequest(@NotNull(message = "Status is required") ActivityStatus status) {
    }

    public record GenerateRoadmapRequest(@Min(4) @Max(16) Integer targetWeeks) {
    }
}
