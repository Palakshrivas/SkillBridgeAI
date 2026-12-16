package com.skillbridge.service.impl;

import com.skillbridge.dto.DashboardDtos;
import com.skillbridge.dto.ProgressDtos;
import com.skillbridge.dto.SkillDtos;
import com.skillbridge.entity.AIConversation;
import com.skillbridge.entity.Assessment;
import com.skillbridge.entity.CodeReview;
import com.skillbridge.entity.CodingChallenge;
import com.skillbridge.entity.CodingSubmission;
import com.skillbridge.entity.LearningRoadmap;
import com.skillbridge.entity.Project;
import com.skillbridge.entity.ProjectSubmission;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.enums.ActivityStatus;
import com.skillbridge.entity.enums.AssessmentStatus;
import com.skillbridge.entity.enums.MilestoneStatus;
import com.skillbridge.entity.enums.ProjectStatus;
import com.skillbridge.entity.enums.SimulationStatus;
import com.skillbridge.entity.enums.SubmissionStatus;
import com.skillbridge.repository.AIConversationRepository;
import com.skillbridge.repository.AssessmentRepository;
import com.skillbridge.repository.CodeReviewRepository;
import com.skillbridge.repository.CodingChallengeRepository;
import com.skillbridge.repository.CodingSubmissionRepository;
import com.skillbridge.repository.IndustrySimulationRepository;
import com.skillbridge.repository.LearningRoadmapRepository;
import com.skillbridge.repository.ProgressReportRepository;
import com.skillbridge.repository.ProjectRepository;
import com.skillbridge.repository.ProjectSubmissionRepository;
import com.skillbridge.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Aggregates every module's stored data into the student dashboard. No hard-coded metrics. */
@Service
public class DashboardService {

    private final CurrentUserService currentUserService;
    private final SkillGapService skillGapService;
    private final ReadinessService readinessService;
    private final ActivityTracker activityTracker;
    private final PlatformService platformService;
    private final CodingSubmissionRepository submissionRepository;
    private final CodingChallengeRepository challengeRepository;
    private final AssessmentRepository assessmentRepository;
    private final LearningRoadmapRepository roadmapRepository;
    private final ProjectRepository projectRepository;
    private final ProjectSubmissionRepository projectSubmissionRepository;
    private final CodeReviewRepository codeReviewRepository;
    private final ProgressReportRepository progressReportRepository;
    private final AIConversationRepository conversationRepository;
    private final IndustrySimulationRepository simulationRepository;

    public DashboardService(CurrentUserService currentUserService, SkillGapService skillGapService, ReadinessService readinessService,
                            ActivityTracker activityTracker, PlatformService platformService,
                            CodingSubmissionRepository submissionRepository, CodingChallengeRepository challengeRepository,
                            AssessmentRepository assessmentRepository, LearningRoadmapRepository roadmapRepository,
                            ProjectRepository projectRepository, ProjectSubmissionRepository projectSubmissionRepository,
                            CodeReviewRepository codeReviewRepository, ProgressReportRepository progressReportRepository,
                            AIConversationRepository conversationRepository, IndustrySimulationRepository simulationRepository) {
        this.currentUserService = currentUserService;
        this.skillGapService = skillGapService;
        this.readinessService = readinessService;
        this.activityTracker = activityTracker;
        this.platformService = platformService;
        this.submissionRepository = submissionRepository;
        this.challengeRepository = challengeRepository;
        this.assessmentRepository = assessmentRepository;
        this.roadmapRepository = roadmapRepository;
        this.projectRepository = projectRepository;
        this.projectSubmissionRepository = projectSubmissionRepository;
        this.codeReviewRepository = codeReviewRepository;
        this.progressReportRepository = progressReportRepository;
        this.conversationRepository = conversationRepository;
        this.simulationRepository = simulationRepository;
    }

    @Transactional(readOnly = true)
    public DashboardDtos.DashboardResponse build() {
        StudentProfile profile = currentUserService.student();
        Long profileId = profile.getId();

        List<SkillDtos.SkillScoreDto> scores = skillGapService.skillScores(profile);
        SkillDtos.SkillGapReport report = skillGapService.buildReport(profile, scores);

        // ---------------- coding activity
        List<CodingSubmission> submissions = submissionRepository.findByStudentProfileIdOrderBySubmittedAtDesc(profileId);
        Set<Long> solvedIds = new HashSet<>();
        int realSubs = 0, acceptedSubs = 0;
        for (CodingSubmission s : submissions) {
            if (s.isDemo()) {
                continue;
            }
            realSubs++;
            if (s.getStatus() == SubmissionStatus.ACCEPTED) {
                acceptedSubs++;
                solvedIds.add(s.getChallenge().getId());
            }
        }
        double acceptanceRate = realSubs == 0 ? 0 : SkillEvidenceService.round(acceptedSubs * 100d / realSubs);

        List<DashboardDtos.ActivityPoint> codingActivity = new ArrayList<>();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        DateTimeFormatter dayFormat = DateTimeFormatter.ofPattern("EEE dd", Locale.ENGLISH);
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            int count = (int) submissions.stream()
                    .filter(s -> s.getSubmittedAt() != null && LocalDate.ofInstant(s.getSubmittedAt(), ZoneOffset.UTC).equals(day))
                    .count();
            codingActivity.add(new DashboardDtos.ActivityPoint(day.format(dayFormat), count));
        }

        // ---------------- roadmap & projects
        LearningRoadmap roadmap = roadmapRepository.findFirstByStudentProfileIdAndActiveTrueOrderByGeneratedAtDesc(profileId).orElse(null);
        int activitiesTotal = roadmap == null ? 0 : roadmap.getActivities().size();
        int activitiesCompleted = roadmap == null ? 0 : (int) roadmap.getActivities().stream().filter(a -> a.getStatus() == ActivityStatus.COMPLETED).count();
        int roadmapProgress = activitiesTotal == 0 ? 0 : (int) Math.round(activitiesCompleted * 100d / activitiesTotal);

        List<Project> projects = projectRepository.findByStudentProfileIdOrderByCreatedAtDesc(profileId).stream().filter(p -> !p.isTemplate()).toList();
        int notStarted = (int) projects.stream().filter(p -> p.getStatus() == ProjectStatus.GENERATED).count();
        int inProgress = (int) projects.stream().filter(p -> p.getStatus() == ProjectStatus.IN_PROGRESS || p.getStatus() == ProjectStatus.SUBMITTED).count();
        int submitted = (int) projects.stream().filter(p -> p.getStatus() == ProjectStatus.SUBMITTED).count();
        int evaluated = (int) projects.stream().filter(p -> p.getStatus() == ProjectStatus.EVALUATED).count();
        Project activeProject = projects.stream().filter(p -> p.getStatus() != ProjectStatus.EVALUATED).findFirst().orElse(projects.isEmpty() ? null : projects.get(0));
        int activeProgress = 0;
        if (activeProject != null && !activeProject.getMilestones().isEmpty()) {
            int done = (int) activeProject.getMilestones().stream().filter(m -> m.getStatus() == MilestoneStatus.COMPLETED).count();
            activeProgress = (int) Math.round(done * 100d / activeProject.getMilestones().size());
        }
        DashboardDtos.ProjectProgress projectProgress = new DashboardDtos.ProjectProgress(projects.size(), notStarted, inProgress, submitted,
                evaluated, activeProject == null ? null : activeProject.getTitle(), activeProgress);

        // ---------------- assessments & feedback
        List<Assessment> assessments = assessmentRepository.findByStudentProfileIdOrderByStartedAtDesc(profileId);
        List<Assessment> completed = assessments.stream().filter(a -> a.getStatus() == AssessmentStatus.COMPLETED).toList();
        boolean hasAssessment = !completed.isEmpty();
        Assessment latest = completed.isEmpty() ? null : completed.get(0);

        List<DashboardDtos.FeedbackItem> feedback = new ArrayList<>();
        if (latest != null && latest.getResult() != null) {
            feedback.add(new DashboardDtos.FeedbackItem("Skill Gap Analysis",
                    truncate(latest.getResult().getNarrative() == null ? latest.getResult().getRoadmapSummary() : latest.getResult().getNarrative(), 260),
                    "Skill Assessment", latest.getResult().getGeneratedAt(), latest.getResult().isDemo()));
        }
        for (Project project : projects) {
            var latestSub = projectSubmissionRepository.findFirstByProjectIdOrderBySubmittedAtDesc(project.getId());
            if (latestSub.isPresent() && latestSub.get().getAiFeedback() != null) {
                ProjectSubmission s = latestSub.get();
                feedback.add(new DashboardDtos.FeedbackItem("Project evaluation: " + truncate(project.getTitle(), 60),
                        truncate(s.getAiFeedback(), 260), "Project Engine", s.getReviewedAt() != null ? s.getReviewedAt() : s.getSubmittedAt(), s.isDemo()));
                break;
            }
        }
        List<CodeReview> reviews = codeReviewRepository.findByStudentProfileIdOrderByCreatedAtDesc(profileId);
        if (!reviews.isEmpty()) {
            CodeReview r = reviews.get(0);
            feedback.add(new DashboardDtos.FeedbackItem("Code review: " + truncate(r.getTitle(), 50), truncate(r.getSummary(), 260),
                    "Code Review", r.getCreatedAt(), r.isDemo()));
        }
        progressReportRepository.findFirstByStudentProfileIdOrderByGeneratedAtDesc(profileId).ifPresent(rep -> feedback.add(
                new DashboardDtos.FeedbackItem("Industry readiness snapshot: " + rep.getReadinessScore() + "/100",
                        truncate(String.join(" ", com.skillbridge.util.JsonUtil.toStringList(rep.getRecommendedActions())), 260),
                        "Progress Reports", rep.getGeneratedAt(), false)));
        feedback.sort(Comparator.comparing(DashboardDtos.FeedbackItem::at).reversed());

        // ---------------- progress history (assessment theory/practical + readiness snapshots)
        List<DashboardDtos.ProgressPoint> history = new ArrayList<>();
        int idx = 1;
        List<Assessment> chronological = new ArrayList<>(completed);
        chronological.sort(Comparator.comparing(Assessment::getStartedAt));
        for (Assessment a : chronological) {
            String label = a.getType().name().equals("FINAL") ? "Final assessment" : "Assessment " + (idx++);
            history.add(new DashboardDtos.ProgressPoint(label, a.getCompletedAt(), a.getTheoryScore(), a.getPracticalScore(), null));
        }
        progressReportRepository.findByStudentProfileIdOrderByGeneratedAtDesc(profileId).stream()
                .sorted(Comparator.comparing(com.skillbridge.entity.ProgressReport::getGeneratedAt))
                .forEach(r -> history.add(new DashboardDtos.ProgressPoint(truncate(r.getPeriodLabel(), 28), r.getGeneratedAt(), null, null, r.getReadinessScore())));
        history.sort(Comparator.comparing(DashboardDtos.ProgressPoint::at));

        // ---------------- readiness + next activity
        ProgressDtos.ReadinessResponse readiness = readinessService.compute(profile);
        DashboardDtos.NextActivity next = nextActivity(hasAssessment, roadmap, report, projects);

        long mentorConversations = conversationRepository.countByStudentProfileId(profileId);
        long simulationsCompleted = simulationRepository.countByStudentProfileIdAndStatus(profileId, SimulationStatus.COMPLETED);
        DashboardDtos.CoreModuleStats core = new DashboardDtos.CoreModuleStats(
                report.hasEvidence() ? report.theoryToPracticeGap() : null, completed.size(), solvedIds.size(), realSubs,
                (int) mentorConversations, projects.size(), evaluated, reviews.size(), (int) simulationsCompleted, hasAssessment);

        double overallSkillScore = scores.stream().filter(s -> s.practicalEvidence() > 0).mapToDouble(SkillDtos.SkillScoreDto::practicalScore).average().orElse(0d);
        int streak = profile.getLearningStreak();
        if (activityTracker.daysSinceLastActivity(profile) > 1) {
            streak = 0; // streak is broken if the last activity was before yesterday
        }

        return new DashboardDtos.DashboardResponse(profile.getDisplayName(), profile.getUser().isDemo(), report.hasEvidence(),
                SkillEvidenceService.round(overallSkillScore), report.overallTheory(), report.overallPractical(),
                report.hasEvidence() ? report.theoryToPracticeGap() : 0d, scores, report.weakest(), report.strongest(),
                solvedIds.size(), realSubs, acceptanceRate, codingActivity, streak, roadmapProgress, activitiesCompleted, activitiesTotal,
                projectProgress, next, feedback.size() > 5 ? feedback.subList(0, 5) : feedback, history, readiness, core,
                platformService.aiLive(), platformService.judge0Configured(), Instant.now());
    }

    private DashboardDtos.NextActivity nextActivity(boolean hasAssessment, LearningRoadmap roadmap, SkillDtos.SkillGapReport report, List<Project> projects) {
        if (!hasAssessment) {
            return new DashboardDtos.NextActivity("Take the diagnostic assessment",
                    "8 theory questions + 8 practical tasks covering Java, OOP, DSA, SQL, debugging, REST APIs, Spring Boot, React and Git. It takes about 20–25 minutes.",
                    "/skill-assessment", "You have not been assessed yet — the Skill Gap Analyzer needs evidence before it can guide you.", "Assessment");
        }
        if (roadmap != null) {
            var nextActivity = roadmap.getActivities().stream()
                    .filter(a -> a.getStatus() != ActivityStatus.COMPLETED)
                    .findFirst().orElse(null);
            if (nextActivity != null) {
                String link = "/roadmap";
                String title = nextActivity.getTitle();
                if (title.toLowerCase(Locale.ROOT).contains("coding lab")) {
                    link = "/coding-lab";
                } else if (title.toLowerCase(Locale.ROOT).contains("industry simulator")) {
                    link = "/industry-simulator";
                } else if (title.toLowerCase(Locale.ROOT).contains("capstone")) {
                    link = "/project-engine";
                }
                return new DashboardDtos.NextActivity(title, truncate(nextActivity.getDescription(), 220), link,
                        "Next uncompleted step in your personalized roadmap (week " + nextActivity.getWeekNumber() + ").", "Roadmap");
            }
        }
        if (!report.weakest().isEmpty()) {
            String weakSkill = report.weakest().get(0).name();
            CodingChallenge match = challengeRepository.findAllByOrderByIdAsc().stream()
                    .filter(c -> c.getSkill() != null && c.getSkill().getName().equals(weakSkill)).findFirst().orElse(null);
            if (match != null) {
                return new DashboardDtos.NextActivity("Solve \"" + match.getTitle() + "\"",
                        "A " + match.getDifficulty().name().toLowerCase(Locale.ROOT) + " challenge tagged " + weakSkill
                                + " — your evidence shows this is a priority area (practical " + report.weakest().get(0).practicalScore() + "/100).",
                        "/coding-lab?challenge=" + match.getId(), "Targets your weakest skill: " + weakSkill + ".", "Coding Lab");
            }
        }
        if (projects.isEmpty()) {
            return new DashboardDtos.NextActivity("Generate your first real-world project",
                    "The Project Engine recommends a project based on your skill gaps and tracks it through milestones to evaluation.",
                    "/project-engine", "Projects turn your knowledge into demonstrable experience.", "Project Engine");
        }
        return new DashboardDtos.NextActivity("Ask the AI Coding Mentor to review your latest code",
                "Paste your latest attempt and choose a mode: Explain, Find Bug, Hints or Improve.", "/ai-mentor",
                "Keep the feedback loop going — mentor questions also sharpen your debugging skills.", "AI Mentor");
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        String clean = value.replaceAll("\\s+", " ").trim();
        return clean.length() <= max ? clean : clean.substring(0, max - 1) + "…";
    }
}
