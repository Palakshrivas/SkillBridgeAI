package com.skillbridge.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.skillbridge.dto.ProgressDtos;
import com.skillbridge.dto.SkillDtos;
import com.skillbridge.entity.PlatformSetting;
import com.skillbridge.entity.ProgressReport;
import com.skillbridge.entity.Project;
import com.skillbridge.entity.ProjectMilestone;
import com.skillbridge.entity.ProjectSubmission;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.enums.ProjectStatus;
import com.skillbridge.entity.enums.SubmissionStatus;
import com.skillbridge.exception.ApiException;
import com.skillbridge.repository.CodingSubmissionRepository;
import com.skillbridge.repository.PlatformSettingRepository;
import com.skillbridge.repository.ProgressReportRepository;
import com.skillbridge.repository.ProjectMilestoneRepository;
import com.skillbridge.repository.ProjectRepository;
import com.skillbridge.repository.ProjectSubmissionRepository;
import com.skillbridge.security.CurrentUserService;
import com.skillbridge.util.JsonUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Industry Readiness Score. Every dimension is computed from evidence stored by other modules.
 * Weights are configurable by an administrator (platform_settings key "readiness.weights").
 */
@Service
public class ReadinessService {

    public static final String WEIGHTS_KEY = "readiness.weights";

    private static final Map<String, String> LABELS = new LinkedHashMap<>();
    private static final Map<String, Double> DEFAULT_WEIGHTS = new LinkedHashMap<>();

    static {
        LABELS.put("coding", "Coding Ability");
        LABELS.put("problemSolving", "Problem Solving");
        LABELS.put("projectDevelopment", "Project Development");
        LABELS.put("debugging", "Debugging");
        LABELS.put("databaseApi", "Database & API Skills");
        LABELS.put("workflow", "Development Workflow");
        LABELS.put("communication", "Communication & Collaboration");

        DEFAULT_WEIGHTS.put("coding", 0.25);
        DEFAULT_WEIGHTS.put("problemSolving", 0.20);
        DEFAULT_WEIGHTS.put("projectDevelopment", 0.20);
        DEFAULT_WEIGHTS.put("debugging", 0.10);
        DEFAULT_WEIGHTS.put("databaseApi", 0.10);
        DEFAULT_WEIGHTS.put("workflow", 0.10);
        DEFAULT_WEIGHTS.put("communication", 0.05);
    }

    private record Metric(double score, int evidenceCount, String summary) {
    }

    private final PlatformSettingRepository settingRepository;
    private final ProgressReportRepository reportRepository;
    private final SkillGapService skillGapService;
    private final CodingSubmissionRepository submissionRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final ProjectSubmissionRepository projectSubmissionRepository;
    private final com.skillbridge.repository.StudentProfileRepository studentProfileRepository;
    private final CurrentUserService currentUserService;

    public ReadinessService(PlatformSettingRepository settingRepository, ProgressReportRepository reportRepository,
                            SkillGapService skillGapService, CodingSubmissionRepository submissionRepository,
                            ProjectRepository projectRepository, ProjectMilestoneRepository milestoneRepository,
                            ProjectSubmissionRepository projectSubmissionRepository,
                            com.skillbridge.repository.StudentProfileRepository studentProfileRepository,
                            CurrentUserService currentUserService) {
        this.settingRepository = settingRepository;
        this.reportRepository = reportRepository;
        this.skillGapService = skillGapService;
        this.submissionRepository = submissionRepository;
        this.projectRepository = projectRepository;
        this.milestoneRepository = milestoneRepository;
        this.projectSubmissionRepository = projectSubmissionRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.currentUserService = currentUserService;
    }

    /** Default dimension weights (copied so callers cannot mutate the constants). */
    public static Map<String, Double> defaultWeights() {
        return new LinkedHashMap<>(DEFAULT_WEIGHTS);
    }

    // ------------------------------------------------------------------ weights

    public Map<String, Double> getWeights() {
        return settingRepository.findBySettingKey(WEIGHTS_KEY)
                .map(PlatformSetting::getSettingValue)
                .map(json -> {
                    try {
                        Map<String, Double> stored = JsonUtil.mapper().readValue(json, new TypeReference<LinkedHashMap<String, Double>>() {
                        });
                        Map<String, Double> ordered = new LinkedHashMap<>();
                        for (String key : DEFAULT_WEIGHTS.keySet()) {
                            ordered.put(key, stored.getOrDefault(key, DEFAULT_WEIGHTS.get(key)));
                        }
                        return ordered;
                    } catch (Exception e) {
                        return new LinkedHashMap<>(DEFAULT_WEIGHTS);
                    }
                })
                .orElseGet(() -> new LinkedHashMap<>(DEFAULT_WEIGHTS));
    }

    @Transactional
    public Map<String, Double> updateWeights(Map<String, Double> requested) {
        if (requested == null || requested.isEmpty()) {
            throw ApiException.badRequest("Weights are required");
        }
        for (String key : requested.keySet()) {
            if (!DEFAULT_WEIGHTS.containsKey(key)) {
                throw ApiException.badRequest("Unknown readiness dimension: " + key);
            }
        }
        double total = 0d;
        for (String key : DEFAULT_WEIGHTS.keySet()) {
            Double value = requested.get(key);
            if (value == null || value < 0 || value > 100) {
                throw ApiException.badRequest("Weight for '" + key + "' must be between 0 and 100");
            }
            total += value;
        }
        if (total <= 0) {
            throw ApiException.badRequest("Weights must sum to a positive value");
        }
        Map<String, Double> normalized = new LinkedHashMap<>();
        for (String key : DEFAULT_WEIGHTS.keySet()) {
            normalized.put(key, Math.round(requested.get(key) / total * 10000d) / 10000d);
        }
        PlatformSetting setting = settingRepository.findBySettingKey(WEIGHTS_KEY)
                .orElseGet(() -> new PlatformSetting(WEIGHTS_KEY, null, "Industry readiness score dimension weights (fractions summing to 1.0)"));
        setting.setSettingValue(JsonUtil.toJson(normalized));
        settingRepository.save(setting);
        return normalized;
    }

    // ------------------------------------------------------------------ computation

    @Transactional(readOnly = true)
    public ProgressDtos.ReadinessResponse compute(StudentProfile profile) {
        Map<String, Double> weights = getWeights();
        List<SkillDtos.SkillScoreDto> skills = skillGapService.skillScores(profile);
        Long profileId = profile.getId();

        // --- coding
        Metric codingSkills = skillAverage(skills, s -> List.of("JAVA", "OOP", "DSA").contains(s.category()));
        long realSubs = submissionRepository.findByStudentProfileIdOrderBySubmittedAtDesc(profileId).stream()
                .filter(s -> !s.isDemo()).count();
        long accepted = submissionRepository.findByStudentProfileIdOrderBySubmittedAtDesc(profileId).stream()
                .filter(s -> !s.isDemo() && s.getStatus() == SubmissionStatus.ACCEPTED).count();
        double codingScore;
        int codingEvidence = codingSkills.evidenceCount() + (int) realSubs;
        String codingSummary;
        if (codingSkills.evidenceCount() > 0 && realSubs > 0) {
            double acceptance = accepted * 100d / realSubs;
            codingScore = 0.6 * codingSkills.score() + 0.4 * acceptance;
            codingSummary = "Skill practical avg " + fmt(codingSkills.score()) + " + " + accepted + "/" + realSubs + " coding submissions accepted";
        } else if (realSubs > 0) {
            codingScore = accepted * 100d / realSubs;
            codingSummary = accepted + "/" + realSubs + " coding submissions accepted";
        } else if (codingSkills.evidenceCount() > 0) {
            codingScore = codingSkills.score();
            codingSummary = "Practical scores from " + codingSkills.evidenceCount() + " coding-related skills";
        } else {
            codingScore = 0;
            codingSummary = "No coding evidence yet";
        }
        Metric coding = new Metric(round(codingScore), codingEvidence, codingSummary);

        // --- problem solving
        Metric dbg = skillAverage(skills, s -> s.name().equals("Problem Solving") || "DSA".equals(s.category()));
        Metric problemSolving = new Metric(dbg.score(), dbg.evidenceCount(),
                dbg.evidenceCount() > 0 ? "Practical scores from " + dbg.evidenceCount() + " DSA / problem-solving skills" : "No problem-solving evidence yet");

        // --- project development
        List<Project> projects = projectRepository.findByStudentProfileIdOrderByCreatedAtDesc(profileId).stream()
                .filter(p -> !p.isTemplate()).toList();
        double projectTotal = 0;
        int evaluatedCount = 0;
        for (Project project : projects) {
            double progress = progressPercent(project);
            double eval = 0;
            var latest = projectSubmissionRepository.findFirstByProjectIdOrderBySubmittedAtDesc(project.getId());
            if (latest.isPresent() && latest.get().getAiScore() != null) {
                eval = latest.get().getAiScore();
                evaluatedCount++;
            }
            projectTotal += 0.5 * progress + 0.5 * eval;
        }
        double projectScore = projects.isEmpty() ? 0 : projectTotal / projects.size();
        Metric projectDevelopment = new Metric(round(projectScore), projects.size(),
                projects.isEmpty() ? "No project evidence yet"
                        : projects.size() + " project(s), " + evaluatedCount + " evaluated; average of milestone progress and evaluation score");

        // --- debugging
        Metric debugging = singleSkill(skills, "Debugging", "Debugging evidence from assessments, simulations and submissions");

        // --- database & API
        Metric databaseApi = skillAverage(skills, s -> List.of("SQL Joins & Queries", "Database Design", "REST API Design").contains(s.name()));

        // --- workflow
        Metric workflow = skillAverage(skills, s -> List.of("Git & GitHub Workflow", "Testing & Code Quality").contains(s.name()));

        // --- communication
        Metric communication = skillAverage(skills, s -> List.of("Clean Code & Review", "Agile & Collaboration").contains(s.name()));

        Map<String, Metric> metrics = new LinkedHashMap<>();
        metrics.put("coding", coding);
        metrics.put("problemSolving", problemSolving);
        metrics.put("projectDevelopment", projectDevelopment);
        metrics.put("debugging", debugging);
        metrics.put("databaseApi", databaseApi);
        metrics.put("workflow", workflow);
        metrics.put("communication", communication);

        List<ProgressDtos.DimensionDetail> dimensions = new ArrayList<>();
        double overall = 0;
        double totalWeight = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        boolean hasEvidence = false;
        for (Map.Entry<String, Metric> entry : metrics.entrySet()) {
            String key = entry.getKey();
            Metric metric = entry.getValue();
            double weight = weights.getOrDefault(key, 0d);
            dimensions.add(new ProgressDtos.DimensionDetail(key, LABELS.get(key), weight, metric.score(), metric.summary(), metric.evidenceCount()));
            overall += weight / totalWeight * metric.score();
            if (metric.evidenceCount() > 0) {
                hasEvidence = true;
            }
        }
        overall = hasEvidence ? round(overall) : 0d;

        List<String> strengths = new ArrayList<>();
        List<String> weaknesses = new ArrayList<>();
        for (ProgressDtos.DimensionDetail d : dimensions) {
            if (d.evidenceCount() == 0) {
                continue;
            }
            if (d.score() >= 65) {
                strengths.add(d.label() + " (" + fmt(d.score()) + "/100)");
            } else if (d.score() < 50) {
                weaknesses.add(d.label() + " (" + fmt(d.score()) + "/100)");
            }
        }
        List<String> actions = recommendedActions(dimensions, weaknesses, hasEvidence);

        List<ProgressDtos.ReadinessHistoryPoint> history = reportRepository.findByStudentProfileIdOrderByGeneratedAtDesc(profileId).stream()
                .sorted(Comparator.comparing(ProgressReport::getGeneratedAt))
                .map(r -> new ProgressDtos.ReadinessHistoryPoint(r.getPeriodLabel(), r.getReadinessScore(), r.getGeneratedAt()))
                .toList();

        return new ProgressDtos.ReadinessResponse(hasEvidence, overall, level(overall, hasEvidence), dimensions, weights,
                strengths, weaknesses, actions, history, Instant.now());
    }

    private List<String> recommendedActions(List<ProgressDtos.DimensionDetail> dims, List<String> weaknesses, boolean hasEvidence) {
        List<String> actions = new ArrayList<>();
        if (!hasEvidence) {
            actions.add("Take the diagnostic assessment in Skill Assessment to establish your readiness baseline.");
            return actions;
        }
        dims.stream().filter(d -> d.evidenceCount() > 0 && d.score() < 50)
                .sorted(Comparator.comparingDouble(ProgressDtos.DimensionDetail::weight).reversed())
                .forEach(d -> actions.add(switch (d.key()) {
                    case "coding" -> "Solve one Java or DSA challenge in the Coding Lab and submit it for test evaluation.";
                    case "problemSolving" -> "Practise DSA-tagged challenges (arrays, hashing, two pointers) and use the AI Mentor's hint mode before giving up.";
                    case "projectDevelopment" -> "Start a project in the Project Engine, complete its milestones and submit it for evaluation.";
                    case "debugging" -> "Use the AI Mentor 'Find My Bug' mode on failing code and complete the Debugging simulation.";
                    case "databaseApi" -> "Practise SQL joins and design the database schema and REST endpoints for your project.";
                    case "workflow" -> "Complete the Git & GitHub workflow simulation and open a pull request on your project.";
                    case "communication" -> "Run your latest code through Code Review and write a clear pull-request description.";
                    default -> "Review your weakest skill in the Skill Gap Analyzer.";
                }));
        if (actions.isEmpty()) {
            actions.add("You are on track — start your next project or attempt a harder challenge to keep growing.");
        }
        return actions;
    }

    public static String level(double overall, boolean hasEvidence) {
        if (!hasEvidence) {
            return "Not assessed";
        }
        if (overall >= 85) {
            return "Industry Ready";
        }
        if (overall >= 70) {
            return "Job Ready";
        }
        if (overall >= 50) {
            return "Developing";
        }
        if (overall >= 30) {
            return "Emerging";
        }
        return "Beginner";
    }

    private Metric singleSkill(List<SkillDtos.SkillScoreDto> skills, String name, String summary) {
        SkillDtos.SkillScoreDto s = skills.stream().filter(x -> x.name().equals(name)).findFirst().orElse(null);
        if (s == null || s.practicalEvidence() == 0) {
            return new Metric(0, 0, "No " + name.toLowerCase() + " evidence yet");
        }
        return new Metric(s.practicalScore(), s.practicalEvidence(), summary);
    }

    private Metric skillAverage(List<SkillDtos.SkillScoreDto> skills, java.util.function.Predicate<SkillDtos.SkillScoreDto> filter) {
        List<SkillDtos.SkillScoreDto> matched = skills.stream().filter(filter).filter(s -> s.practicalEvidence() > 0).toList();
        if (matched.isEmpty()) {
            return new Metric(0, 0, "No evidence yet");
        }
        double avg = matched.stream().mapToDouble(SkillDtos.SkillScoreDto::practicalScore).average().orElse(0);
        return new Metric(round(avg), matched.size(),
                "Practical avg across " + matched.stream().map(SkillDtos.SkillScoreDto::name).limit(3).reduce((a, b) -> a + ", " + b).orElse("") + (matched.size() > 3 ? "…" : ""));
    }

    private int progressPercent(Project project) {
        List<ProjectMilestone> milestones = project.getMilestones();
        if (milestones.isEmpty()) {
            return 0;
        }
        int completed = (int) milestones.stream().filter(m -> m.getStatus() == com.skillbridge.entity.enums.MilestoneStatus.COMPLETED).count();
        return (int) Math.round(completed * 100d / milestones.size());
    }

    // ------------------------------------------------------------------ reports

    @Transactional
    public ProgressDtos.ProgressReportDto generateReport(String periodLabel, boolean touch) {
        StudentProfile profile = currentUserService.student();
        return generateReport(profile, periodLabel, touch);
    }

    @Transactional
    public ProgressDtos.ProgressReportDto generateReport(StudentProfile profile, String label, boolean touch) {
        ProgressDtos.ReadinessResponse readiness = compute(profile);
        ProgressReport report = new ProgressReport();
        report.setStudentProfile(profile);
        String period = label == null || label.isBlank()
                ? "Snapshot " + DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm").withZone(ZoneOffset.UTC).format(Instant.now())
                : label;
        if (period.length() > 160) {
            period = period.substring(0, 157) + "...";
        }
        report.setPeriodLabel(period);
        report.setReadinessScore(readiness.overall());
        Map<String, Double> byKey = new LinkedHashMap<>();
        for (ProgressDtos.DimensionDetail d : readiness.dimensions()) {
            byKey.put(d.key(), d.score());
        }
        report.setCodingScore(byKey.getOrDefault("coding", 0d));
        report.setProblemSolvingScore(byKey.getOrDefault("problemSolving", 0d));
        report.setProjectScore(byKey.getOrDefault("projectDevelopment", 0d));
        report.setDebuggingScore(byKey.getOrDefault("debugging", 0d));
        report.setDatabaseApiScore(byKey.getOrDefault("databaseApi", 0d));
        report.setWorkflowScore(byKey.getOrDefault("workflow", 0d));
        report.setCommunicationScore(byKey.getOrDefault("communication", 0d));
        report.setStrengths(JsonUtil.toJson(readiness.strengths()));
        report.setWeaknesses(JsonUtil.toJson(readiness.weaknesses()));
        report.setRecommendedActions(JsonUtil.toJson(readiness.recommendedActions()));
        Map<String, Double> snapshot = new LinkedHashMap<>();
        for (SkillDtos.SkillScoreDto s : skillGapService.skillScores(profile)) {
            if (s.practicalEvidence() > 0 || s.theoryEvidence() > 0) {
                snapshot.put(s.name(), s.practicalScore());
            }
        }
        report.setSnapshotJson(JsonUtil.toJson(snapshot));
        report.setGeneratedAt(Instant.now());
        report = reportRepository.save(report);
        if (touch) {
            profile.setLastActiveAt(Instant.now());
            studentProfileRepository.save(profile);
        }
        return toDto(report);
    }

    @Transactional(readOnly = true)
    public List<ProgressDtos.ProgressReportDto> myReports() {
        StudentProfile profile = currentUserService.student();
        return reportRepository.findByStudentProfileIdOrderByGeneratedAtDesc(profile.getId()).stream().map(this::toDto).toList();
    }

    public ProgressDtos.ProgressReportDto toDto(ProgressReport r) {
        Map<String, Double> snapshot;
        try {
            snapshot = r.getSnapshotJson() == null ? Map.of()
                    : JsonUtil.mapper().readValue(r.getSnapshotJson(), new TypeReference<LinkedHashMap<String, Double>>() {
            });
        } catch (Exception e) {
            snapshot = Map.of();
        }
        return new ProgressDtos.ProgressReportDto(r.getId(), r.getPeriodLabel(), r.getReadinessScore(), r.getCodingScore(),
                r.getProblemSolvingScore(), r.getProjectScore(), r.getDebuggingScore(), r.getDatabaseApiScore(),
                r.getWorkflowScore(), r.getCommunicationScore(), JsonUtil.toStringList(r.getStrengths()),
                JsonUtil.toStringList(r.getWeaknesses()), JsonUtil.toStringList(r.getRecommendedActions()), snapshot, r.getGeneratedAt());
    }

    private static double round(double v) {
        return SkillEvidenceService.round(v);
    }

    private static String fmt(double v) {
        return String.valueOf(SkillEvidenceService.round(v));
    }
}
