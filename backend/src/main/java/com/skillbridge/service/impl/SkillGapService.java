package com.skillbridge.service.impl;

import com.skillbridge.dto.SkillDtos;
import com.skillbridge.entity.Assessment;
import com.skillbridge.entity.AssessmentResult;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.StudentSkill;
import com.skillbridge.integration.ai.AiChatMessage;
import com.skillbridge.integration.ai.AiResult;
import com.skillbridge.integration.ai.AiService;
import com.skillbridge.repository.AssessmentRepository;
import com.skillbridge.repository.AssessmentResultRepository;
import com.skillbridge.util.LearningContentLibrary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * CORE INNOVATION 1 — AI Skill Gap Analyzer.
 *
 * Every number produced here is derived from evidence rows in student_skills:
 * theory score, practical score, gap = theory - practice. Recommendations, priorities and
 * projects are rule-based on those numbers; the narrative can be enriched by the LLM when configured.
 */
@Service
public class SkillGapService {

    private final SkillEvidenceService evidenceService;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final AiService aiService;

    public SkillGapService(SkillEvidenceService evidenceService, AssessmentRepository assessmentRepository,
                           AssessmentResultRepository assessmentResultRepository, AiService aiService) {
        this.evidenceService = evidenceService;
        this.assessmentRepository = assessmentRepository;
        this.assessmentResultRepository = assessmentResultRepository;
        this.aiService = aiService;
    }

    @Transactional
    public List<SkillDtos.SkillScoreDto> skillScores(StudentProfile profile) {
        List<StudentSkill> rows = evidenceService.rows(profile);
        if (rows.isEmpty()) {
            rows = evidenceService.ensureSkillRows(profile);
        }
        return rows.stream()
                .map(evidenceService::toDto)
                .sorted(Comparator.comparing(SkillDtos.SkillScoreDto::skillId))
                .toList();
    }

    /** Delegates the classification of a raw student-skill evidence row (used by admin reporting). */
    public String status(StudentSkill row) {
        return evidenceService.status(row);
    }

    @Transactional
    public SkillDtos.SkillGapReport analyze(StudentProfile profile) {
        List<SkillDtos.SkillScoreDto> scores = skillScores(profile);
        return buildReport(profile, scores);
    }

    public SkillDtos.SkillGapReport buildReport(StudentProfile profile, List<SkillDtos.SkillScoreDto> scores) {
        List<SkillDtos.SkillScoreDto> assessed = scores.stream()
                .filter(s -> s.theoryEvidence() > 0 || s.practicalEvidence() > 0).toList();

        double overallTheory = round(assessed.stream().filter(s -> s.theoryEvidence() > 0)
                .mapToDouble(SkillDtos.SkillScoreDto::theoryScore).average().orElse(0d));
        double overallPractical = round(assessed.stream().filter(s -> s.practicalEvidence() > 0)
                .mapToDouble(SkillDtos.SkillScoreDto::practicalScore).average().orElse(0d));
        double gap = Math.max(0d, round(overallTheory - overallPractical));

        List<SkillDtos.SkillScoreDto> strongest = assessed.stream()
                .filter(s -> s.practicalEvidence() > 0 || s.theoryScore() >= 60)
                .sorted(Comparator.comparingDouble(SkillDtos.SkillScoreDto::practicalScore).reversed()
                        .thenComparing(Comparator.comparingDouble(SkillDtos.SkillScoreDto::theoryScore).reversed()))
                .limit(3).toList();

        List<SkillDtos.SkillScoreDto> weakest = assessed.stream()
                .filter(s -> !"STRONG".equals(s.status()))
                .sorted(Comparator.comparingDouble(SkillDtos.SkillScoreDto::practicalScore)
                        .thenComparing(Comparator.comparingDouble(SkillDtos.SkillScoreDto::gap).reversed()))
                .limit(4).toList();

        // Missing industry skills: industry-relevant skills with low/absent practical evidence.
        List<String> missing = assessed.stream()
                .filter(s -> s.practicalScore() < 50)
                .sorted(Comparator.comparingDouble(SkillDtos.SkillScoreDto::practicalScore))
                .map(s -> {
                    if (s.practicalEvidence() == 0) {
                        return s.name() + " — no practical evidence yet";
                    }
                    return s.name() + " — practical " + fmt(s.practicalScore()) + "/100 vs theory " + fmt(s.theoryScore()) + "/100";
                })
                .limit(6).toList();

        // Recommended exercises from the curated library, targeted at the weakest skills.
        List<String> exercises = new ArrayList<>();
        for (SkillDtos.SkillScoreDto weak : weakest) {
            for (LearningContentLibrary.Exercise ex : LearningContentLibrary.exercisesFor(weak.name())) {
                if (exercises.size() >= 9) {
                    break;
                }
                exercises.add(weak.name() + ": " + ex.title() + " (" + ex.type().name().toLowerCase() + ", " + ex.hours() + "h) — " + ex.description());
            }
        }

        // Recommended projects mapped from the weakest skill categories.
        Map<String, String> projectByCategory = new LinkedHashMap<>();
        projectByCategory.put("SQL", "E-Commerce Order Analytics Database");
        projectByCategory.put("DATABASE", "E-Commerce Order Analytics Database");
        projectByCategory.put("JAVA", "Inventory Management Console Application");
        projectByCategory.put("OOP", "Inventory Management Console Application");
        projectByCategory.put("SPRING", "Clinic Appointment Booking API");
        projectByCategory.put("REST_API", "Task Tracking REST API with Role-Based Access");
        projectByCategory.put("REACT", "Personal Finance Dashboard");
        projectByCategory.put("DSA", "Task Tracking REST API with Role-Based Access");
        projectByCategory.put("DEBUGGING", "Clinic Appointment Booking API");
        projectByCategory.put("PROBLEM_SOLVING", "Task Tracking REST API with Role-Based Access");
        projectByCategory.put("WORKFLOW", "Campus Recruitment Management System");
        projectByCategory.put("TESTING", "Clinic Appointment Booking API");
        projectByCategory.put("SOFTWARE_FUNDAMENTALS", "Campus Recruitment Management System");
        projectByCategory.put("COMMUNICATION", "Campus Recruitment Management System");
        LinkedHashSet<String> projects = new LinkedHashSet<>();
        for (SkillDtos.SkillScoreDto weak : weakest) {
            String p = projectByCategory.getOrDefault(weak.category(), "Campus Recruitment Management System");
            projects.add(p + " — recommended to strengthen " + weak.name());
        }
        if (projects.isEmpty()) {
            projects.add("Campus Recruitment Management System — start here after your diagnostic assessment");
        }

        // Personalized priorities, including repeated-failure detection.
        List<String> priorities = new ArrayList<>();
        int week = 1;
        for (SkillDtos.SkillScoreDto weak : weakest) {
            StringBuilder sb = new StringBuilder("Week " + week + " — " + weak.name() + ": ");
            if ("GAP".equals(weak.status())) {
                sb.append("your theory (").append(fmt(weak.theoryScore())).append(") is well ahead of your practice (")
                        .append(fmt(weak.practicalScore())).append("). Convert knowledge into working code with hands-on exercises.");
            } else if ("WEAK".equals(weak.status())) {
                if (weak.practicalEvidence() >= 2) {
                    sb.append("repeated attempts show a confirmed weakness (practical ").append(fmt(weak.practicalScore()))
                            .append(" across ").append(weak.practicalEvidence()).append(" pieces of evidence). Revisit fundamentals with guided hints before retrying.");
                } else {
                    sb.append("practical evidence is still low (").append(fmt(weak.practicalScore())).append("). Practise the basics and attempt a tagged coding challenge.");
                }
            } else {
                sb.append("practical ").append(fmt(weak.practicalScore())).append(" vs theory ").append(fmt(weak.theoryScore()))
                        .append(". Keep building with intermediate exercises.");
            }
            priorities.add(sb.toString());
            week++;
        }
        if (priorities.isEmpty()) {
            priorities.add("Complete the diagnostic assessment to generate your personalized priorities.");
        }

        String narrative = latestStoredNarrative(profile).orElseGet(() -> deterministicNarrative(overallTheory, overallPractical, gap, weakest, strongest));
        boolean narrativeDemo = latestStoredNarrativeDemo(profile);

        return new SkillDtos.SkillGapReport(
                !assessed.isEmpty(), overallTheory, overallPractical, gap, scores, strongest, weakest,
                missing, exercises, new ArrayList<>(projects), priorities, narrative, narrativeDemo, assessed.size(), Instant.now());
    }

    private Optional<String> latestStoredNarrative(StudentProfile profile) {
        for (Assessment assessment : assessmentRepository.findByStudentProfileIdOrderByStartedAtDesc(profile.getId())) {
            if (assessment.getResult() != null) {
                return Optional.ofNullable(assessment.getResult().getNarrative());
            }
        }
        return Optional.empty();
    }

    private boolean latestStoredNarrativeDemo(StudentProfile profile) {
        for (Assessment assessment : assessmentRepository.findByStudentProfileIdOrderByStartedAtDesc(profile.getId())) {
            if (assessment.getResult() != null) {
                return assessment.getResult().isDemo();
            }
        }
        return false;
    }

    public String deterministicNarrative(double theory, double practical, double gap,
                                          List<SkillDtos.SkillScoreDto> weakest, List<SkillDtos.SkillScoreDto> strongest) {
        StringBuilder sb = new StringBuilder();
        sb.append("Overall, your theoretical knowledge averages ").append(fmt(theory))
                .append("/100 while your demonstrated practical ability averages ").append(fmt(practical))
                .append("/100, a theory-to-practice gap of ").append(fmt(gap)).append(" points. ");
        if (gap >= 20) {
            sb.append("That gap means you understand concepts on paper better than you can currently implement them — the exact gap SkillBridge AI is designed to close. ");
        } else if (gap >= 8) {
            sb.append("Your practical ability mostly keeps up with your theory, with a few skills lagging behind. ");
        } else {
            sb.append("Your practice currently keeps pace with your theory. ");
        }
        if (!strongest.isEmpty()) {
            sb.append("Your strongest evidence is in ").append(strongest.stream().map(SkillDtos.SkillScoreDto::name).limit(2).collect(Collectors.joining(" and "))).append(". ");
        }
        if (!weakest.isEmpty()) {
            sb.append("Priority focus areas: ").append(weakest.stream().map(SkillDtos.SkillScoreDto::name).collect(Collectors.joining(", "))).append(". ");
            SkillDtos.SkillScoreDto first = weakest.get(0);
            if (first.practicalEvidence() >= 2 && first.practicalScore() < 50) {
                sb.append("Repeated low practical outcomes in ").append(first.name())
                        .append(" confirm a persistent weakness there; targeted exercises and a mini-project are recommended before moving on.");
            } else {
                sb.append("Start with ").append(first.name())
                        .append(" using the exercises and project suggested below, then re-assess to update this profile.");
            }
        }
        return sb.toString().trim();
    }

    /** Generates the narrative with the LLM when configured; otherwise a deterministic, labelled demo narrative. */
    public AiResult generateNarrative(StudentProfile profile, SkillDtos.SkillGapReport report) {
        String fallback = deterministicNarrative(report.overallTheory(), report.overallPractical(), report.theoryToPracticeGap(),
                report.weakest(), report.strongest());
        String system = "You are the SkillBridge AI Skill Gap Analyzer. Write a concise, encouraging, evidence-based narrative (120-160 words) "
                + "explaining a student's theory vs practical skill gap using ONLY the provided scores. Do not invent scores.";
        String user = "Student: " + profile.getDisplayName()
                + "\nCareer goal: " + safe(profile.getCareerGoal())
                + "\nTheory average: " + report.overallTheory() + ", Practical average: " + report.overallPractical()
                + ", Gap: " + report.theoryToPracticeGap()
                + "\nSkills (name | theory | practical | gap | status): "
                + report.skills().stream().filter(s -> s.theoryEvidence() > 0 || s.practicalEvidence() > 0)
                .map(s -> s.name() + " | " + s.theoryScore() + " | " + s.practicalScore() + " | " + s.gap() + " | " + s.status())
                .collect(Collectors.joining("; "));
        try {
            return aiService.complete(system, List.of(AiChatMessage.user(user)), 0.4, 450, () -> fallback);
        } catch (Exception e) {
            return new AiResult(fallback, true, "demo-engine", AiService.DEMO_NOTICE);
        }
    }

    /** Refreshes the stored narrative on the most recent completed assessment result. */
    @Transactional
    public void storeNarrative(AssessmentResult result, SkillDtos.SkillGapReport report, StudentProfile profile) {
        AiResult narrative = generateNarrative(profile, report);
        result.setNarrative(narrative.content());
        result.setAiGenerated(!narrative.demo());
        result.setDemo(narrative.demo());
        assessmentResultRepository.save(result);
        result.getAssessment().setDemo(narrative.demo());
        assessmentRepository.save(result.getAssessment());
    }

    public static String fmt(double value) {
        return String.valueOf(SkillEvidenceService.round(value));
    }

    private static String safe(String s) {
        return s == null || s.isBlank() ? "not specified" : s;
    }

    private static double round(double value) {
        return SkillEvidenceService.round(value);
    }
}
