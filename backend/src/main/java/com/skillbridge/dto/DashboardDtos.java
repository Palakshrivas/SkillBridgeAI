package com.skillbridge.dto;

import java.time.Instant;
import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record ActivityPoint(String label, int value) {
    }

    public record ProgressPoint(String label, Instant at, Double theory, Double practical, Double readiness) {
    }

    public record ProjectProgress(
            int total,
            int notStarted,
            int inProgress,
            int submitted,
            int evaluated,
            String activeProjectTitle,
            int activeProjectProgress) {
    }

    public record NextActivity(String title, String description, String link, String reason, String category) {
    }

    public record FeedbackItem(String title, String text, String source, Instant at, boolean demo) {
    }

    public record CoreModuleStats(
            Double theoryToPracticeGap,
            int assessmentsCompleted,
            int codingAccepted,
            int codingAttempts,
            int mentorConversations,
            int projectsGenerated,
            int projectsEvaluated,
            int codeReviews,
            int simulationsCompleted,
            boolean hasAssessment) {
    }

    public record DashboardResponse(
            String studentName,
            boolean demoAccount,
            boolean assessed,
            double overallSkillScore,
            double overallTheory,
            double overallPractical,
            double gap,
            List<SkillDtos.SkillScoreDto> skills,
            List<SkillDtos.SkillScoreDto> weakest,
            List<SkillDtos.SkillScoreDto> strongest,
            int codingSolved,
            int codingSubmissions,
            double acceptanceRate,
            List<ActivityPoint> codingActivity,
            int learningStreak,
            int roadmapProgress,
            int activitiesCompleted,
            int activitiesTotal,
            ProjectProgress projectProgress,
            NextActivity nextActivity,
            List<FeedbackItem> recentFeedback,
            List<ProgressPoint> progressHistory,
            ProgressDtos.ReadinessResponse readiness,
            CoreModuleStats core,
            boolean aiLive,
            boolean judge0Configured,
            Instant generatedAt) {
    }
}
