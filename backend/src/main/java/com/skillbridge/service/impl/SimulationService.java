package com.skillbridge.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.skillbridge.dto.SimulationDtos;
import com.skillbridge.entity.IndustrySimulation;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.enums.SimulationStatus;
import com.skillbridge.entity.enums.SimulationType;
import com.skillbridge.exception.ApiException;
import com.skillbridge.repository.IndustrySimulationRepository;
import com.skillbridge.security.CurrentUserService;
import com.skillbridge.util.JsonUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Industry Workflow Simulator: scenario catalogue, attempts and deterministic rubric grading. */
@Service
public class SimulationService {

    public record StepDef(String title, String instruction, String hint, List<String> keyPoints) {
    }

    public record Overview(List<SimulationDtos.ScenarioDto> available, List<SimulationDtos.ScenarioDto> attempts) {
    }

    private final IndustrySimulationRepository simulationRepository;
    private final SkillEvidenceService evidenceService;
    private final ActivityTracker activityTracker;
    private final CurrentUserService currentUserService;

    public SimulationService(IndustrySimulationRepository simulationRepository, SkillEvidenceService evidenceService,
                             ActivityTracker activityTracker, CurrentUserService currentUserService) {
        this.simulationRepository = simulationRepository;
        this.evidenceService = evidenceService;
        this.activityTracker = activityTracker;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public Overview overview() {
        StudentProfile profile = currentUserService.student();
        List<SimulationDtos.ScenarioDto> available = simulationRepository.findByStudentProfileIsNullOrderByIdAsc().stream()
                .map(s -> toDto(s, false)).toList();
        List<SimulationDtos.ScenarioDto> attempts = simulationRepository.findByStudentProfileIdOrderByCreatedAtDesc(profile.getId()).stream()
                .map(s -> toDto(s, "COMPLETED".equals(s.getStatus().name()))).toList();
        return new Overview(available, attempts);
    }

    @Transactional
    public SimulationDtos.ScenarioDto start(Long templateId) {
        return startFor(currentUserService.student(), templateId);
    }

    /** Profile-aware variant used by the demo-data seeder. */
    @Transactional
    public SimulationDtos.ScenarioDto startFor(StudentProfile profile, Long templateId) {
        IndustrySimulation template = simulationRepository.findById(templateId)
                .filter(s -> s.getStudentProfile() == null)
                .orElseThrow(() -> ApiException.notFound("Simulation scenario not found"));
        IndustrySimulation attempt = new IndustrySimulation();
        attempt.setStudentProfile(profile);
        attempt.setTitle(template.getTitle());
        attempt.setScenarioType(template.getScenarioType());
        attempt.setDifficulty(template.getDifficulty());
        attempt.setDescription(template.getDescription());
        attempt.setStepsJson(template.getStepsJson());
        attempt.setExpectedOutcome(template.getExpectedOutcome());
        attempt.setStatus(SimulationStatus.IN_PROGRESS);
        attempt.setStartedAt(Instant.now());
        attempt.setDemo(false);
        attempt = simulationRepository.save(attempt);
        activityTracker.touch(profile);
        return toDto(attempt, false);
    }

    @Transactional
    public SimulationDtos.SimulationResult submit(Long attemptId, String answer) {
        return submitFor(currentUserService.student(), attemptId, answer);
    }

    @Transactional
    public SimulationDtos.SimulationResult submitFor(StudentProfile profile, Long attemptId, String answer) {
        IndustrySimulation attempt = simulationRepository.findByIdAndStudentProfileId(attemptId, profile.getId())
                .orElseThrow(() -> ApiException.notFound("Simulation attempt not found"));
        if (attempt.getStatus() == SimulationStatus.COMPLETED) {
            throw ApiException.badRequest("This simulation attempt has already been submitted");
        }
        List<StepDef> steps = parseSteps(attempt.getStepsJson());
        String normalized = answer == null ? "" : answer.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        int totalPoints = 0, matchedPoints = 0;
        List<SimulationDtos.StepCoverage> coverage = new ArrayList<>();
        List<String> improvements = new ArrayList<>();
        for (StepDef step : steps) {
            List<String> matched = new ArrayList<>();
            List<String> missed = new ArrayList<>();
            for (String kp : step.keyPoints()) {
                totalPoints++;
                boolean hit = containsAny(normalized, kp);
                if (hit) {
                    matchedPoints++;
                    matched.add(kp);
                } else {
                    missed.add(kp);
                }
            }
            boolean covered = step.keyPoints().isEmpty() || matched.size() * 2 >= step.keyPoints().size();
            coverage.add(new SimulationDtos.StepCoverage(step.title(), covered, matched, missed));
            if (!covered) {
                improvements.add("Revisit \"" + step.title() + "\": " + (step.hint() == null || step.hint().isBlank()
                        ? "make sure you cover: " + String.join(", ", missed) + "."
                        : step.hint()));
            }
        }
        double score = totalPoints == 0 ? 0 : SkillEvidenceService.round(matchedPoints * 100d / totalPoints);
        boolean passed = score >= 60d;
        StringBuilder feedback = new StringBuilder();
        feedback.append(passed ? "Passed — " : "Not passed yet — ").append("you covered ").append(matchedPoints).append(" of ")
                .append(totalPoints).append(" key points (score ").append(score).append("/100). ");
        if (passed) {
            feedback.append("You demonstrated the core workflow expected in this scenario.");
        } else {
            feedback.append("Review the improvement notes below, refine your answer and try a new attempt.");
        }
        if (improvements.isEmpty()) {
            improvements.add("Excellent coverage. Try a harder scenario or apply this workflow in your project.");
        }

        attempt.setSubmittedAnswer(answer);
        attempt.setScore(score);
        attempt.setFeedback(feedback.toString());
        attempt.setStatus(SimulationStatus.COMPLETED);
        attempt.setCompletedAt(Instant.now());
        simulationRepository.save(attempt);

        String skillName = skillForType(attempt.getScenarioType());
        if (skillName != null) {
            evidenceService.recordPracticalByName(profile, skillName, score);
        }
        activityTracker.touch(profile);

        return new SimulationDtos.SimulationResult(attempt.getId(), score, passed, coverage, feedback.toString(), improvements, attempt.getCompletedAt());
    }

    public static String skillForType(SimulationType type) {
        return switch (type) {
            case GIT -> "Git & GitHub Workflow";
            case DEBUGGING -> "Debugging";
            case TESTING -> "Testing & Code Quality";
            case CODE_REVIEW -> "Clean Code & Review";
            case API -> "REST API Design";
            case AGILE -> "Agile & Collaboration";
        };
    }

    /** Key point matching: a key point may list synonyms separated by '|'. */
    private boolean containsAny(String answerLower, String keyPoint) {
        for (String alt : keyPoint.split("\\|")) {
            String needle = alt.trim().toLowerCase(Locale.ROOT);
            if (!needle.isEmpty() && answerLower.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    public List<StepDef> parseSteps(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return JsonUtil.mapper().readValue(json, new TypeReference<List<StepDef>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    private SimulationDtos.ScenarioDto toDto(IndustrySimulation s, boolean revealKeyPoints) {
        List<SimulationDtos.StepDto> steps = new ArrayList<>();
        List<StepDef> defs = parseSteps(s.getStepsJson());
        for (int i = 0; i < defs.size(); i++) {
            StepDef d = defs.get(i);
            steps.add(new SimulationDtos.StepDto(i + 1, d.title(), d.instruction(), d.hint(), revealKeyPoints ? d.keyPoints() : List.of()));
        }
        return new SimulationDtos.ScenarioDto(s.getId(), s.getTitle(), s.getScenarioType().name(), s.getDifficulty().name(),
                s.getDescription(), steps, s.getExpectedOutcome(), s.getStatus().name(),
                revealKeyPoints ? s.getSubmittedAnswer() : null, s.getScore(), s.getFeedback(), s.isDemo(), s.getStartedAt(), s.getCompletedAt());
    }
}
