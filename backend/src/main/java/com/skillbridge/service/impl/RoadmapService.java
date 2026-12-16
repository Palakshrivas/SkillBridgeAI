package com.skillbridge.service.impl;

import com.skillbridge.dto.RoadmapDtos;
import com.skillbridge.dto.SkillDtos;
import com.skillbridge.entity.LearningActivity;
import com.skillbridge.entity.LearningRoadmap;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.enums.ActivityStatus;
import com.skillbridge.entity.enums.ActivityType;
import com.skillbridge.exception.ApiException;
import com.skillbridge.repository.LearningActivityRepository;
import com.skillbridge.repository.LearningRoadmapRepository;
import com.skillbridge.repository.SkillRepository;
import com.skillbridge.security.CurrentUserService;
import com.skillbridge.util.LearningContentLibrary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/** Personalized, dynamically regenerated learning roadmap driven by the Skill Gap Analyzer. */
@Service
public class RoadmapService {

    private static final List<String> BASELINE_ORDER = List.of(
            "Java Fundamentals", "OOP & Inheritance", "Arrays & Strings", "SQL Joins & Queries",
            "Spring Boot", "REST API Design", "React Fundamentals", "Git & GitHub Workflow");

    private static final Map<String, String> SIMULATION_FOR_SKILL = Map.of(
            "Git & GitHub Workflow", "Hotfix release: feature branch, pull request and merge conflict",
            "Debugging", "Production bug triage: NullPointerException in order processing",
            "Testing & Code Quality", "Write JUnit 5 tests for a pricing service",
            "Clean Code & Review", "Review a pull request with three hidden defects",
            "REST API Design", "Design a paginated, secured REST API for job applications",
            "Agile & Collaboration", "Sprint planning: estimate stories and commit to a sprint goal");

    private final LearningRoadmapRepository roadmapRepository;
    private final LearningActivityRepository activityRepository;
    private final SkillRepository skillRepository;
    private final SkillGapService skillGapService;
    private final ActivityTracker activityTracker;
    private final CurrentUserService currentUserService;

    public RoadmapService(LearningRoadmapRepository roadmapRepository, LearningActivityRepository activityRepository,
                          SkillRepository skillRepository, SkillGapService skillGapService,
                          ActivityTracker activityTracker, CurrentUserService currentUserService) {
        this.roadmapRepository = roadmapRepository;
        this.activityRepository = activityRepository;
        this.skillRepository = skillRepository;
        this.skillGapService = skillGapService;
        this.activityTracker = activityTracker;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public RoadmapDtos.RoadmapDto getActive() {
        StudentProfile profile = currentUserService.student();
        return roadmapRepository.findFirstByStudentProfileIdAndActiveTrueOrderByGeneratedAtDesc(profile.getId())
                .map(this::toDto).orElse(null);
    }

    @Transactional
    public RoadmapDtos.RoadmapDto generate(Integer targetWeeks) {
        StudentProfile profile = currentUserService.student();
        RoadmapDtos.RoadmapDto generated = generateFor(profile, targetWeeks);
        activityTracker.touch(profile);
        return generated;
    }

    @Transactional
    public RoadmapDtos.RoadmapDto generateFor(StudentProfile profile, Integer targetWeeks) {
        List<SkillDtos.SkillScoreDto> scores = skillGapService.skillScores(profile);
        SkillDtos.SkillGapReport report = skillGapService.buildReport(profile, scores);

        // 1) Focus on the weakest evidenced skills first.
        LinkedHashSet<String> focus = new LinkedHashSet<>();
        scores.stream()
                .filter(s -> s.practicalEvidence() > 0 && s.practicalScore() < 70 && !"STRONG".equals(s.status()))
                .sorted(Comparator.comparingDouble(SkillDtos.SkillScoreDto::practicalScore))
                .limit(4)
                .forEach(s -> focus.add(s.name()));

        // 2) Fill with non-strong baseline skills, preferring ones with no evidence yet.
        for (String baseline : BASELINE_ORDER) {
            if (focus.size() >= 5) {
                break;
            }
            SkillDtos.SkillScoreDto s = scores.stream().filter(x -> x.name().equals(baseline)).findFirst().orElse(null);
            if (s != null && !"STRONG".equals(s.status()) && !focus.contains(baseline)) {
                focus.add(baseline);
            }
        }
        // 3) Ensure a full plan even for brand-new or fully-strong profiles.
        for (String baseline : List.of("Spring Boot", "React Fundamentals", "Git & GitHub Workflow", "REST API Design")) {
            if (focus.size() >= 6) {
                break;
            }
            if (!focus.contains(baseline)) {
                focus.add(baseline);
            }
        }
        List<String> focusList = new ArrayList<>(focus).subList(0, Math.min(6, focus.size()));

        // Deactivate previous roadmaps.
        for (LearningRoadmap old : roadmapRepository.findByStudentProfileIdOrderByGeneratedAtDesc(profile.getId())) {
            if (old.isActive()) {
                old.setActive(false);
                roadmapRepository.save(old);
            }
        }

        int weeks = focusList.size() + 1;
        LearningRoadmap roadmap = new LearningRoadmap();
        roadmap.setStudentProfile(profile);
        roadmap.setTitle("Personalized " + weeks + "-Week Roadmap");
        roadmap.setTargetWeeks(targetWeeks != null ? Math.max(targetWeeks, weeks) : weeks);
        roadmap.setGeneratedAt(Instant.now());
        roadmap.setActive(true);
        roadmap.setDemo(false);
        String focusText = String.join(", ", focusList);
        roadmap.setSummary("Generated from your skill-gap analysis on "
                + DateTimeFormatter.ofPattern("dd MMM yyyy").withZone(ZoneOffset.UTC).format(Instant.now())
                + ". Focus areas: " + focusText + ". Each week combines guided learning with hands-on practice, and the final week builds a capstone project.");
        roadmapRepository.save(roadmap);

        int week = 1;
        for (String skillName : focusList) {
            SkillDtos.SkillScoreDto score = scores.stream().filter(s -> s.name().equals(skillName)).findFirst().orElse(null);
            List<LearningContentLibrary.Exercise> exercises = LearningContentLibrary.exercisesFor(skillName);
            int count = 0;
            for (LearningContentLibrary.Exercise ex : exercises) {
                if (count >= 2) {
                    break;
                }
                addActivity(roadmap, week, ex.title(), exerciseDescription(ex, score), ex.type(), skillName, ex.hours(), ex.resourceUrl());
                count++;
            }
            // Practice challenge in the Coding Lab
            String challengeName = switch (skillName) {
                case "Arrays & Strings" -> "Two Sum";
                case "Hashing & Collections" -> "Group Anagrams";
                case "Two Pointers & Sliding Window" -> "Longest Substring Without Repeating Characters";
                case "Recursion & Dynamic Programming" -> "Climbing Stairs";
                case "OOP & Inheritance" -> "Bank Account with Inheritance";
                default -> null;
            };
            if (challengeName != null) {
                addActivity(roadmap, week, "Coding Lab: " + challengeName,
                        "Solve '" + challengeName + "' in the Coding Lab, submit it, and if stuck ask the AI Mentor for progressive hints instead of the solution.",
                        ActivityType.PRACTICE, skillName, 1.0, null);
            }
            String simulation = SIMULATION_FOR_SKILL.get(skillName);
            if (simulation != null) {
                addActivity(roadmap, week, "Industry Simulator: " + simulation,
                        "Complete the scenario in the Industry Simulator; your score becomes practical evidence for this skill.",
                        ActivityType.SIMULATION, skillName, 1.0, null);
            }
            week++;
        }

        // Capstone week driven by the weakest skill's recommended project.
        String projectTitle = report.recommendedProjects().isEmpty() ? "Campus Recruitment Management System"
                : report.recommendedProjects().get(0).split(" — ")[0];
        addActivity(roadmap, week, "Capstone Project: " + projectTitle,
                "Generate this project in the Real-World Project Engine, complete every milestone, push your code to GitHub and submit it for evaluation. "
                        + (report.weakest().isEmpty() ? "" : "It specifically targets your weakest area: " + report.weakest().get(0).name() + "."),
                ActivityType.PROJECT, null, 12.0, null);

        roadmap = roadmapRepository.save(roadmap);
        return toDto(roadmap);
    }

    private void addActivity(LearningRoadmap roadmap, int week, String title, String description, ActivityType type,
                             String skillName, double hours, String resourceUrl) {
        LearningActivity activity = new LearningActivity();
        activity.setRoadmap(roadmap);
        activity.setWeekNumber(week);
        activity.setTitle(title.length() > 195 ? title.substring(0, 195) : title);
        activity.setDescription(description);
        activity.setType(type);
        activity.setStatus(ActivityStatus.PENDING);
        activity.setEstimatedHours(hours);
        activity.setResourceUrl(resourceUrl);
        if (skillName != null) {
            skillRepository.findByNameIgnoreCase(skillName).ifPresent(activity::setSkill);
        }
        roadmap.getActivities().add(activity);
    }

    private String exerciseDescription(LearningContentLibrary.Exercise ex, SkillDtos.SkillScoreDto score) {
        StringBuilder sb = new StringBuilder(ex.description());
        if (score != null && (score.theoryEvidence() > 0 || score.practicalEvidence() > 0)) {
            sb.append(" Your current baseline: theory ").append(score.theoryScore()).append("/100, practical ")
                    .append(score.practicalScore()).append("/100.");
        }
        return sb.toString();
    }

    @Transactional
    public RoadmapDtos.RoadmapDto updateActivity(Long activityId, ActivityStatus status) {
        StudentProfile profile = currentUserService.student();
        LearningActivity activity = activityRepository.findByIdAndRoadmapStudentProfileId(activityId, profile.getId())
                .orElseThrow(() -> ApiException.notFound("Roadmap activity not found"));
        activity.setStatus(status);
        activity.setCompletedAt(status == ActivityStatus.COMPLETED ? Instant.now() : null);
        activityRepository.save(activity);
        activityTracker.touch(profile);
        return toDto(activity.getRoadmap());
    }

    public RoadmapDtos.RoadmapDto toDto(LearningRoadmap roadmap) {
        List<RoadmapDtos.ActivityDto> activities = roadmap.getActivities().stream().map(this::toActivityDto).toList();
        Map<Integer, List<RoadmapDtos.ActivityDto>> byWeek = new LinkedHashMap<>();
        for (RoadmapDtos.ActivityDto a : activities) {
            byWeek.computeIfAbsent(a.weekNumber(), k -> new ArrayList<>()).add(a);
        }
        List<RoadmapDtos.WeekGroup> weeks = new ArrayList<>();
        for (Map.Entry<Integer, List<RoadmapDtos.ActivityDto>> entry : byWeek.entrySet()) {
            List<RoadmapDtos.ActivityDto> list = entry.getValue();
            int completed = (int) list.stream().filter(a -> "COMPLETED".equals(a.status())).count();
            RoadmapDtos.ActivityDto first = list.get(0);
            String theme = first.skill() != null ? first.skill()
                    : (first.title().startsWith("Capstone") ? "Capstone Project" : "Practice");
            weeks.add(new RoadmapDtos.WeekGroup(entry.getKey(), theme, list.size(), completed, list));
        }
        int total = activities.size();
        int completed = (int) activities.stream().filter(a -> "COMPLETED".equals(a.status())).count();
        int percent = total == 0 ? 0 : (int) Math.round(completed * 100d / total);
        return new RoadmapDtos.RoadmapDto(roadmap.getId(), roadmap.getTitle(), roadmap.getSummary(), roadmap.getTargetWeeks(),
                roadmap.isActive(), roadmap.getGeneratedAt(), roadmap.isDemo(), percent, total, completed, weeks, activities);
    }

    private RoadmapDtos.ActivityDto toActivityDto(LearningActivity a) {
        return new RoadmapDtos.ActivityDto(a.getId(), a.getWeekNumber(), a.getTitle(), a.getDescription(), a.getType().name(),
                a.getStatus().name(), a.getSkill() != null ? a.getSkill().getName() : null,
                a.getSkill() != null ? a.getSkill().getCategory().name() : null,
                a.getEstimatedHours(), a.getResourceUrl(), a.getCompletedAt());
    }
}
