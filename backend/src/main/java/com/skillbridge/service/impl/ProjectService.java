package com.skillbridge.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.skillbridge.dto.ProjectDtos;
import com.skillbridge.dto.SkillDtos;
import com.skillbridge.entity.Project;
import com.skillbridge.entity.ProjectMilestone;
import com.skillbridge.entity.ProjectSubmission;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.enums.MilestoneStatus;
import com.skillbridge.entity.enums.ProjectCategory;
import com.skillbridge.entity.enums.ProjectStatus;
import com.skillbridge.entity.enums.SubmissionReviewStatus;
import com.skillbridge.exception.ApiException;
import com.skillbridge.integration.ai.AiChatMessage;
import com.skillbridge.integration.ai.AiResult;
import com.skillbridge.integration.ai.AiService;
import com.skillbridge.repository.ProjectMilestoneRepository;
import com.skillbridge.repository.ProjectRepository;
import com.skillbridge.repository.ProjectSubmissionRepository;
import com.skillbridge.security.CurrentUserService;
import com.skillbridge.util.JsonUtil;
import com.skillbridge.util.ProjectBlueprints;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** CORE INNOVATION 3 — Real-World Project Engine. */
@Service
public class ProjectService {

    private static final Set<String> STOP_WORDS = Set.of("their", "there", "which", "should", "would", "could", "about", "after", "before",
            "under", "using", "users", "student", "students", "system", "application", "implement", "implemented", "returns", "return",
            "where", "with", "from", "that", "this", "must", "have", "been", "will", "each", "only", "also", "into", "when", "then", "than");

    private final ProjectRepository projectRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final ProjectSubmissionRepository submissionRepository;
    private final SkillEvidenceService evidenceService;
    private final SkillGapService skillGapService;
    private final ReadinessService readinessService;
    private final AiService aiService;
    private final RateLimitService rateLimitService;
    private final ActivityTracker activityTracker;
    private final CurrentUserService currentUserService;
    private final SecureRandom random = new SecureRandom();

    public ProjectService(ProjectRepository projectRepository, ProjectMilestoneRepository milestoneRepository,
                          ProjectSubmissionRepository submissionRepository, SkillEvidenceService evidenceService,
                          SkillGapService skillGapService, ReadinessService readinessService, AiService aiService,
                          RateLimitService rateLimitService, ActivityTracker activityTracker, CurrentUserService currentUserService) {
        this.projectRepository = projectRepository;
        this.milestoneRepository = milestoneRepository;
        this.submissionRepository = submissionRepository;
        this.evidenceService = evidenceService;
        this.skillGapService = skillGapService;
        this.readinessService = readinessService;
        this.aiService = aiService;
        this.rateLimitService = rateLimitService;
        this.activityTracker = activityTracker;
        this.currentUserService = currentUserService;
    }

    // ------------------------------------------------------------------ generation

    @Transactional
    public ProjectDtos.ProjectDetail generate(ProjectDtos.GenerateProjectRequest request) {
        return generateFor(currentUserService.student(), request);
    }

    /** Profile-aware variant used by the demo-data seeder. */
    @Transactional
    public ProjectDtos.ProjectDetail generateFor(StudentProfile profile, ProjectDtos.GenerateProjectRequest request) {
        return generateFor(profile, request, true);
    }

    /** allowAi = false keeps seeded demo data deterministic even when a live AI provider is configured. */
    @Transactional
    public ProjectDtos.ProjectDetail generateFor(StudentProfile profile, ProjectDtos.GenerateProjectRequest request, boolean allowAi) {
        rateLimitService.check("ai:project:" + profile.getUser().getEmail(), 10, 60);

        List<SkillDtos.SkillScoreDto> skills = skillGapService.skillScores(profile);
        ProjectCategory category = request.category() != null ? request.category() : inferCategory(skills);
        ProjectBlueprints.Blueprint blueprint = ProjectBlueprints.forCategory(category);

        Project project = null;
        boolean aiGenerated = false;
        if (allowAi && aiService.isLive()) {
            try {
                project = generateWithAi(profile, blueprint, request, skills);
                aiGenerated = true;
            } catch (Exception ignored) {
                project = null;
            }
        }
        if (project == null) {
            project = fromBlueprint(profile, blueprint, request, category);
        }
        project.setTitle(uniqueTitle(project.getTitle()));
        project.setSlug(uniqueSlug(project.getTitle()));
        project.setAiGenerated(aiGenerated);
        project.setStatus(ProjectStatus.GENERATED);
        project.setTemplate(false);
        project.setDemo(false);
        Project saved = saveProjectWithMilestones(project, blueprint);
        activityTracker.touch(profile);
        return toDetail(saved);
    }

    private Project fromBlueprint(StudentProfile profile, ProjectBlueprints.Blueprint bp, ProjectDtos.GenerateProjectRequest req, ProjectCategory category) {
        Project p = new Project();
        p.setStudentProfile(profile);
        String title = bp.title();
        String problem = bp.problemStatement();
        if (req.customIdea() != null && !req.customIdea().isBlank()) {
            problem = problem + "\n\nStudent's custom idea to incorporate: " + req.customIdea().trim();
            if (title.length() < 120) {
                title = title + " — " + req.customIdea().trim();
                if (title.length() > 190) {
                    title = title.substring(0, 187) + "...";
                }
            }
        }
        p.setTitle(title);
        p.setCategory(category);
        p.setDifficulty(bp.difficulty());
        p.setProblemStatement(problem);
        p.setBusinessUseCase(bp.businessUseCase());
        p.setTechnologies(String.join("\n", bp.technologies()));
        p.setFunctionalRequirements(String.join("\n", bp.functionalRequirements()));
        p.setNonFunctionalRequirements(String.join("\n", bp.nonFunctionalRequirements()));
        p.setDatabaseSchema(String.join("\n", bp.databaseSchema()));
        p.setApiEndpoints(String.join("\n", bp.apiEndpoints()));
        p.setTestingRequirements(String.join("\n", bp.testingRequirements()));
        p.setDeploymentRequirements(String.join("\n", bp.deploymentRequirements()));
        p.setEvaluationCriteria(String.join("\n", bp.evaluationCriteria()));
        return p;
    }

    private Project generateWithAi(StudentProfile profile, ProjectBlueprints.Blueprint bp, ProjectDtos.GenerateProjectRequest req,
                                   List<SkillDtos.SkillScoreDto> skills) throws Exception {
        String system = "You are SkillBridge AI's project architect. Generate ONE industry-oriented software project tailored to the student. "
                + "Return ONLY valid JSON (no markdown) with keys: title, problemStatement, businessUseCase, technologies[], "
                + "functionalRequirements[], nonFunctionalRequirements[], databaseSchema[], apiEndpoints[], "
                + "milestones[{title, description}] (7 or 8 items), testingRequirements[], deploymentRequirements[], evaluationCriteria[]. "
                + "Every list item must be a single clear sentence. Use realistic, specific content.";
        String user = "Preferred category: " + bp.category() + "\nRequested difficulty: " + (req.difficulty() != null ? req.difficulty() : bp.difficulty())
                + "\nCareer interest: " + (req.careerInterest() != null ? req.careerInterest() : safe(profile.getCareerGoal()))
                + "\nPreferred technologies: " + (req.preferredTechnologies() == null || req.preferredTechnologies().isEmpty() ? "Java, Spring Boot, React, MySQL" : String.join(", ", req.preferredTechnologies()))
                + "\nCustom idea: " + (req.customIdea() == null ? "none" : req.customIdea())
                + "\nStudent weakest skills: " + skills.stream().filter(s -> s.practicalEvidence() > 0 && s.practicalScore() < 60)
                .sorted((a, b) -> Double.compare(a.practicalScore(), b.practicalScore())).limit(3)
                .map(s -> s.name() + " (" + s.practicalScore() + ")").collect(Collectors.joining(", "))
                + "\nBase reference (improve, do not copy verbatim): " + bp.title() + " — " + bp.problemStatement();
        AiResult result = aiService.complete(system, List.of(AiChatMessage.user(user)), 0.6, 2200, null);
        if (result.demo()) {
            return null;
        }
        String json = extractJson(result.content());
        JsonNode root = JsonUtil.mapper().readTree(json);
        Project p = new Project();
        p.setStudentProfile(profile);
        p.setTitle(required(root, "title", 190));
        p.setCategory(bp.category());
        p.setDifficulty(bp.difficulty());
        p.setProblemStatement(required(root, "problemStatement", 8000));
        p.setBusinessUseCase(text(root, "businessUseCase"));
        p.setTechnologies(String.join("\n", list(root, "technologies")));
        p.setFunctionalRequirements(String.join("\n", list(root, "functionalRequirements")));
        p.setNonFunctionalRequirements(String.join("\n", list(root, "nonFunctionalRequirements")));
        p.setDatabaseSchema(String.join("\n", list(root, "databaseSchema")));
        p.setApiEndpoints(String.join("\n", list(root, "apiEndpoints")));
        p.setTestingRequirements(String.join("\n", list(root, "testingRequirements")));
        p.setDeploymentRequirements(String.join("\n", list(root, "deploymentRequirements")));
        p.setEvaluationCriteria(String.join("\n", list(root, "evaluationCriteria")));
        if (list(root, "functionalRequirements").isEmpty() || root.path("milestones").isEmpty()) {
            return null;
        }
        List<ProjectBlueprints.MilestoneSpec> aiMilestones = new ArrayList<>();
        root.path("milestones").forEach(node -> {
            String title = node.path("title").asText("").trim();
            String desc = node.path("description").asText("").trim();
            if (!title.isEmpty()) {
                aiMilestones.add(new ProjectBlueprints.MilestoneSpec(title, desc));
            }
        });
        if (aiMilestones.size() < 4) {
            return null;
        }
        addMilestones(p, aiMilestones);
        return p;
    }

    private Project saveProjectWithMilestones(Project project, ProjectBlueprints.Blueprint bp) {
        if (project.getMilestones().isEmpty()) {
            addMilestones(project, bp.milestones());
        }
        return projectRepository.save(project);
    }

    private void addMilestones(Project project, List<ProjectBlueprints.MilestoneSpec> specs) {
        int n = specs.size();
        int baseWeight = n == 0 ? 0 : 100 / n;
        int assigned = 0;
        for (int i = 0; i < n; i++) {
            ProjectBlueprints.MilestoneSpec spec = specs.get(i);
            ProjectMilestone m = new ProjectMilestone();
            m.setProject(project);
            m.setOrderIndex(i + 1);
            m.setTitle(spec.title() == null || spec.title().isBlank() ? "Milestone " + (i + 1) : spec.title());
            m.setDescription(spec.description());
            m.setStatus(MilestoneStatus.PENDING);
            int weight = (i == n - 1) ? 100 - assigned : baseWeight;
            assigned += weight;
            m.setWeightPercent(weight);
            project.getMilestones().add(m);
        }
    }

    // ------------------------------------------------------------------ queries

    @Transactional(readOnly = true)
    public List<ProjectDtos.ProjectSummary> listMine() {
        StudentProfile profile = currentUserService.student();
        return projectRepository.findByStudentProfileIdOrderByCreatedAtDesc(profile.getId()).stream()
                .filter(p -> !p.isTemplate()).map(this::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectDtos.ProjectSummary> listTemplates() {
        return projectRepository.findByTemplateTrueOrderByIdAsc().stream().map(this::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public ProjectDtos.ProjectDetail get(Long id) {
        StudentProfile profile = currentUserService.student();
        Project project = projectRepository.findById(id)
                .filter(p -> p.isTemplate() || (p.getStudentProfile() != null && p.getStudentProfile().getId().equals(profile.getId())))
                .orElseThrow(() -> ApiException.notFound("Project not found"));
        return toDetail(project);
    }

    @Transactional
    public ProjectDtos.ProjectDetail start(Long id) {
        return startFor(currentUserService.student(), id);
    }

    @Transactional
    public ProjectDtos.ProjectDetail startFor(StudentProfile profile, Long id) {
        Project project = owned(id, profile);
        if (project.getStatus() == ProjectStatus.GENERATED) {
            project.setStatus(ProjectStatus.IN_PROGRESS);
            project.setStartedAt(Instant.now());
            projectRepository.save(project);
            activityTracker.touch(profile);
        }
        return toDetail(project);
    }

    @Transactional
    public ProjectDtos.ProjectDetail updateMilestone(Long milestoneId, MilestoneStatus status) {
        return updateMilestoneFor(currentUserService.student(), milestoneId, status);
    }

    @Transactional
    public ProjectDtos.ProjectDetail updateMilestoneFor(StudentProfile profile, Long milestoneId, MilestoneStatus status) {
        ProjectMilestone milestone = milestoneRepository.findByIdAndProjectStudentProfileId(milestoneId, profile.getId())
                .orElseThrow(() -> ApiException.notFound("Project milestone not found"));
        milestone.setStatus(status);
        milestone.setCompletedAt(status == MilestoneStatus.COMPLETED ? Instant.now() : null);
        milestoneRepository.save(milestone);
        Project project = milestone.getProject();
        if (project.getStatus() == ProjectStatus.GENERATED) {
            project.setStatus(ProjectStatus.IN_PROGRESS);
            project.setStartedAt(Instant.now());
            projectRepository.save(project);
        } else if (status == MilestoneStatus.COMPLETED) {
            boolean allDone = project.getMilestones().stream().allMatch(m -> m.getStatus() == MilestoneStatus.COMPLETED);
            if (allDone && (project.getStatus() == ProjectStatus.GENERATED || project.getStatus() == ProjectStatus.IN_PROGRESS)) {
                project.setStatus(ProjectStatus.IN_PROGRESS);
                projectRepository.save(project);
            }
        }
        activityTracker.touch(profile);
        return toDetail(project);
    }

    // ------------------------------------------------------------------ submission & evaluation

    @Transactional
    public ProjectDtos.ProjectEvaluationResponse submit(Long projectId, ProjectDtos.ProjectSubmitRequest request) {
        return submitFor(currentUserService.student(), projectId, request);
    }

    @Transactional
    public ProjectDtos.ProjectEvaluationResponse submitFor(StudentProfile profile, Long projectId, ProjectDtos.ProjectSubmitRequest request) {
        return submitFor(profile, projectId, request, true);
    }

    @Transactional
    public ProjectDtos.ProjectEvaluationResponse submitFor(StudentProfile profile, Long projectId, ProjectDtos.ProjectSubmitRequest request, boolean allowAi) {
        Project project = owned(projectId, profile);
        if (project.getStatus() == ProjectStatus.GENERATED) {
            project.setStatus(ProjectStatus.IN_PROGRESS);
            project.setStartedAt(Instant.now());
        }
        ProjectSubmission submission = new ProjectSubmission();
        submission.setProject(project);
        submission.setStudentProfile(profile);
        submission.setGithubUrl(request.githubUrl().trim());
        submission.setDocumentationUrl(blankToNull(request.documentationUrl()));
        submission.setDeploymentUrl(blankToNull(request.deploymentUrl()));
        submission.setNotes(blankToNull(request.notes()));
        submission.setStatus(SubmissionReviewStatus.SUBMITTED);
        submission.setSubmittedAt(Instant.now());
        submission = submissionRepository.save(submission);
        project.setStatus(ProjectStatus.SUBMITTED);
        projectRepository.save(project);

        return evaluate(profile, project, submission, allowAi);
    }

    @Transactional
    public ProjectDtos.ProjectEvaluationResponse evaluate(Long projectId, Long submissionId) {
        StudentProfile profile = currentUserService.student();
        Project project = owned(projectId, profile);
        ProjectSubmission submission = submissionRepository.findById(submissionId)
                .filter(s -> s.getProject().getId().equals(project.getId()))
                .orElseThrow(() -> ApiException.notFound("Submission not found"));
        return evaluate(profile, project, submission, true);
    }

    private ProjectDtos.ProjectEvaluationResponse evaluate(StudentProfile profile, Project project, ProjectSubmission submission, boolean allowAi) {
        List<ProjectMilestone> milestones = project.getMilestones();
        int totalMilestones = milestones.size();
        int completedMilestones = (int) milestones.stream().filter(m -> m.getStatus() == MilestoneStatus.COMPLETED).count();
        double milestonePct = totalMilestones == 0 ? 0 : completedMilestones * 100d / totalMilestones;

        // 1) Milestone coverage (evidence: the student's own milestone tracking on the platform).
        List<ProjectDtos.RequirementCoverage> coverage = new ArrayList<>();
        for (ProjectMilestone m : milestones) {
            boolean done = m.getStatus() == MilestoneStatus.COMPLETED;
            coverage.add(new ProjectDtos.RequirementCoverage("Milestone " + m.getOrderIndex() + ": " + m.getTitle(),
                    done ? "EVIDENCED" : (m.getStatus() == MilestoneStatus.IN_PROGRESS ? "PARTIAL" : "NOT_EVIDENCED"),
                    done ? "Milestone marked completed on the platform" : (m.getStatus() == MilestoneStatus.IN_PROGRESS ? "In progress" : "Not marked completed")));
        }

        // 2) Submission artifacts.
        boolean hasGithub = submission.getGithubUrl() != null && !submission.getGithubUrl().isBlank();
        boolean hasDocs = submission.getDocumentationUrl() != null && !submission.getDocumentationUrl().isBlank();
        boolean hasDeployment = submission.getDeploymentUrl() != null && !submission.getDeploymentUrl().isBlank();
        coverage.add(new ProjectDtos.RequirementCoverage("GitHub repository link", hasGithub ? "EVIDENCED" : "NOT_EVIDENCED",
                hasGithub ? "Link submitted: " + submission.getGithubUrl() : "No repository link submitted"));
        coverage.add(new ProjectDtos.RequirementCoverage("Project documentation", hasDocs ? "EVIDENCED" : (mentions(submission.getNotes(), "readme", "documentation", "docs") ? "PARTIAL" : "NOT_EVIDENCED"),
                hasDocs ? "Documentation link submitted" : (mentions(submission.getNotes(), "readme", "documentation", "docs") ? "Mentioned in notes only" : "No documentation link or mention")));
        coverage.add(new ProjectDtos.RequirementCoverage("Deployment", hasDeployment ? "EVIDENCED" : (mentions(submission.getNotes(), "deploy", "docker", "hosted") ? "PARTIAL" : "NOT_EVIDENCED"),
                hasDeployment ? "Deployment link submitted: " + submission.getDeploymentUrl() : (mentions(submission.getNotes(), "deploy", "docker", "hosted") ? "Deployment described in notes only" : "No deployment link or description")));

        // 3) Functional requirements coverage inferred ONLY from the student's submitted notes.
        List<String> functional = JsonUtil.lines(project.getFunctionalRequirements());
        String notes = submission.getNotes() == null ? "" : submission.getNotes().toLowerCase(Locale.ROOT);
        int mentioned = 0, partial = 0;
        for (String fr : functional) {
            int matched = matchedKeywords(fr, notes);
            String status;
            String evidence;
            if (matched >= 2) {
                status = "EVIDENCED";
                evidence = "Described in the submission notes";
                mentioned++;
            } else if (matched == 1) {
                status = "PARTIAL";
                evidence = "Only partially referenced in the submission notes";
                partial++;
            } else {
                status = "NOT_EVIDENCED";
                evidence = "Not referenced in the submission notes (repository contents were not fetched)";
            }
            coverage.add(new ProjectDtos.RequirementCoverage(fr.length() > 180 ? fr.substring(0, 177) + "..." : fr, status, evidence));
        }
        double requirementPct = functional.isEmpty() ? 0 : (mentioned + 0.5 * partial) * 100d / functional.size();

        // 4) Artifacts & documentation quality.
        double artifactPct = (hasGithub ? 6 : 0) + (hasDocs ? 4 : 0) + (hasDeployment ? 5 : 0);
        int notesLen = submission.getNotes() == null ? 0 : submission.getNotes().trim().length();
        double notesPct = (hasDocs ? 8 : 0) + (notesLen >= 150 ? 7 : notesLen >= 50 ? 4 : 0) + (mentions(notes, "test", "junit", "mockmvc") ? 5 : 0);

        double score = SkillEvidenceService.round(0.45 * milestonePct + 0.15 * artifactPct + 0.20 * requirementPct + 0.20 * notesPct);
        int evidenced = (int) coverage.stream().filter(c -> c.status().equals("EVIDENCED")).count();
        int partialCount = (int) coverage.stream().filter(c -> c.status().equals("PARTIAL")).count();

        List<String> actionItems = new ArrayList<>();
        if (completedMilestones < totalMilestones) {
            actionItems.add("Complete the remaining " + (totalMilestones - completedMilestones) + " milestone(s) and mark them done so their progress is evidenced.");
        }
        if (!hasDocs) {
            actionItems.add("Add a documentation link (README or design document) describing setup, architecture and API usage.");
        }
        if (!hasDeployment) {
            actionItems.add("Deploy the application (for example on Render/Railway/Fly.io) and submit the deployment link.");
        }
        if (requirementPct < 70 && !functional.isEmpty()) {
            actionItems.add("In your submission notes, describe explicitly how each functional requirement was implemented (endpoints, classes, screens).");
        }
        if (!mentions(notes, "test", "junit", "mockmvc")) {
            actionItems.add("Describe the automated tests you wrote and how to run them.");
        }
        if (actionItems.isEmpty()) {
            actionItems.add("Strong submission. Next: add integration tests for the critical flow and request a peer code review.");
        }

        String deterministicFeedback = buildDeterministicFeedback(project, score, completedMilestones, totalMilestones, evidenced, partialCount,
                coverage.size(), hasGithub, hasDocs, hasDeployment, actionItems);

        String feedback = deterministicFeedback;
        boolean demo = true;
        String notice = "Feedback was generated deterministically from your milestone progress and the submission metadata you provided. "
                + "The GitHub repository was NOT fetched or inspected. Configure a live AI provider for narrative feedback.";
        if (allowAi && aiService.isLive()) {
            String system = "You are SkillBridge AI's project evaluator. Evaluate the student's project submission using ONLY the provided information. "
                    + "Never claim to have inspected the GitHub repository or any external link. Be specific and actionable. Return plain text with: "
                    + "strengths, gaps, and 3-5 concrete next actions. Keep it under 220 words.";
            StringBuilder user = new StringBuilder();
            user.append("Project: ").append(project.getTitle()).append("\nProblem: ").append(project.getProblemStatement()).append("\n");
            user.append("Functional requirements:\n").append(project.getFunctionalRequirements()).append("\n");
            user.append("Milestones completed: ").append(completedMilestones).append("/").append(totalMilestones).append("\n");
            user.append("Computed rubric score: ").append(score).append("/100 (milestones 45%, artifacts 15%, requirement notes 20%, documentation quality 20%)\n");
            user.append("Submitted GitHub link: ").append(hasGithub ? "yes" : "no").append("; documentation link: ").append(hasDocs ? "yes" : "no")
                    .append("; deployment link: ").append(hasDeployment ? "yes" : "no").append("\n");
            user.append("Student notes: ").append(submission.getNotes() == null ? "(none)" : submission.getNotes()).append("\n");
            user.append("Action items already identified: ").append(String.join(" | ", actionItems));
            AiResult result = aiService.complete(system, List.of(AiChatMessage.user(user.toString())), 0.4, 700, () -> deterministicFeedback);
            feedback = result.content();
            demo = result.demo();
            notice = result.notice();
        }

        submission.setAiFeedback(feedback);
        submission.setAiScore(score);
        submission.setRequirementCoverage(JsonUtil.toJson(coverage));
        submission.setDemo(demo);
        submission.setStatus(SubmissionReviewStatus.REVIEWED);
        submission.setReviewedAt(Instant.now());
        submission = submissionRepository.save(submission);

        project.setStatus(ProjectStatus.EVALUATED);
        projectRepository.save(project);

        // Feedback loop: project evaluation becomes practical evidence for the technologies used.
        for (String skillName : skillsForTechnologies(project.getTechnologies())) {
            evidenceService.recordPracticalByName(profile, skillName, score);
        }
        readinessService.generateReport(profile, "Project evaluated: " + truncate(project.getTitle(), 60), false);
        activityTracker.touch(profile);

        List<ProjectDtos.RequirementCoverage> savedCoverage = parseCoverage(submission.getRequirementCoverage());
        return new ProjectDtos.ProjectEvaluationResponse(toSubmissionDto(submission), score, feedback, savedCoverage, actionItems,
                !demo, demo, notice);
    }

    private String buildDeterministicFeedback(Project project, double score, int completed, int total, int evidenced, int partial, int totalItems,
                                              boolean hasGithub, boolean hasDocs, boolean hasDeployment, List<String> actionItems) {
        StringBuilder sb = new StringBuilder();
        sb.append("Evaluation of \"").append(project.getTitle()).append("\" — rubric score ").append(score).append("/100.\n\n");
        sb.append("Important: this evaluation is based on your milestone tracking and the metadata you submitted. The GitHub repository was NOT fetched or inspected, so code quality and functionality could not be verified directly.\n\n");
        sb.append("What is evidenced:\n");
        sb.append("- Milestones completed: ").append(completed).append(" of ").append(total).append("\n");
        sb.append("- Artifacts: GitHub ").append(hasGithub ? "✓" : "✗").append(", documentation ").append(hasDocs ? "✓" : "✗")
                .append(", deployment ").append(hasDeployment ? "✓" : "✗").append("\n");
        sb.append("- Requirement coverage from your notes: ").append(evidenced).append(" fully evidenced, ").append(partial)
                .append(" partial out of ").append(totalItems).append(" checked items\n\n");
        sb.append("Recommended next actions:\n");
        int i = 1;
        for (String a : actionItems) {
            sb.append(i++).append(". ").append(a).append("\n");
        }
        return sb.toString().trim();
    }

    // ------------------------------------------------------------------ helpers

    private Project owned(Long id, StudentProfile profile) {
        return projectRepository.findByIdAndStudentProfileId(id, profile.getId())
                .orElseThrow(() -> ApiException.notFound("Project not found"));
    }

    private ProjectCategory inferCategory(List<SkillDtos.SkillScoreDto> skills) {
        SkillDtos.SkillScoreDto weakest = skills.stream()
                .filter(s -> s.practicalEvidence() > 0 && s.practicalScore() < 70 && !"STRONG".equals(s.status()))
                .sorted((a, b) -> Double.compare(a.practicalScore(), b.practicalScore()))
                .findFirst().orElse(null);
        if (weakest == null) {
            return ProjectCategory.FULL_STACK;
        }
        return switch (weakest.category()) {
            case "SQL", "DATABASE" -> ProjectCategory.DATABASE;
            case "JAVA", "OOP" -> ProjectCategory.JAVA;
            case "SPRING" -> ProjectCategory.SPRING_BOOT;
            case "REST_API", "COMMUNICATION", "SOFTWARE_FUNDAMENTALS" -> ProjectCategory.REST_API;
            case "REACT" -> ProjectCategory.REACT;
            default -> ProjectCategory.FULL_STACK;
        };
    }

    public static List<String> skillsForTechnologies(String technologies) {
        String text = technologies == null ? "" : technologies.toLowerCase(Locale.ROOT);
        LinkedHashSet<String> skills = new LinkedHashSet<>();
        if (text.contains("java") || text.contains("jdbc")) {
            skills.add("Java Fundamentals");
        }
        if (text.contains("oop") || text.contains("collections")) {
            skills.add("OOP & Inheritance");
        }
        if (text.contains("spring")) {
            skills.add("Spring Boot");
        }
        if (text.contains("rest") || text.contains("api") || text.contains("swagger") || text.contains("llm") || text.contains("prompt")) {
            skills.add("REST API Design");
        }
        if (text.contains("mysql") || text.contains("sql")) {
            skills.add("SQL Joins & Queries");
            skills.add("Database Design");
        }
        if (text.contains("react")) {
            skills.add("React Fundamentals");
        }
        if (text.contains("git")) {
            skills.add("Git & GitHub Workflow");
        }
        if (text.contains("junit") || text.contains("testing") || text.contains("validation")) {
            skills.add("Testing & Code Quality");
        }
        return new ArrayList<>(skills);
    }

    private ProjectDtos.ProjectSummary toSummary(Project p) {
        int total = p.getMilestones().size();
        int completed = (int) p.getMilestones().stream().filter(m -> m.getStatus() == MilestoneStatus.COMPLETED).count();
        int progress = total == 0 ? 0 : (int) Math.round(completed * 100d / total);
        return new ProjectDtos.ProjectSummary(p.getId(), p.getTitle(), p.getSlug(), p.getCategory().name(), p.getDifficulty().name(),
                p.getStatus().name(), progress, total, completed, p.isTemplate(), p.isDemo(), p.isAiGenerated(), p.getCreatedAt(), p.getStartedAt());
    }

    private ProjectDtos.ProjectDetail toDetail(Project p) {
        List<ProjectDtos.MilestoneDto> milestones = p.getMilestones().stream()
                .map(m -> new ProjectDtos.MilestoneDto(m.getId(), m.getOrderIndex(), m.getTitle(), m.getDescription(), m.getStatus().name(), m.getWeightPercent(), m.getCompletedAt()))
                .toList();
        List<ProjectSubmission> submissions = submissionRepository.findByProjectIdOrderBySubmittedAtDesc(p.getId());
        List<ProjectDtos.ProjectSubmissionDto> submissionDtos = submissions.stream().map(this::toSubmissionDto).toList();
        int total = milestones.size();
        int completed = (int) milestones.stream().filter(m -> m.status().equals("COMPLETED")).count();
        int progress = total == 0 ? 0 : (int) Math.round(completed * 100d / total);
        return new ProjectDtos.ProjectDetail(p.getId(), p.getTitle(), p.getSlug(), p.getCategory().name(), p.getDifficulty().name(),
                p.getStatus().name(), p.getProblemStatement(), p.getBusinessUseCase(), JsonUtil.lines(p.getTechnologies()),
                JsonUtil.lines(p.getFunctionalRequirements()), JsonUtil.lines(p.getNonFunctionalRequirements()),
                JsonUtil.lines(p.getDatabaseSchema()), JsonUtil.lines(p.getApiEndpoints()), JsonUtil.lines(p.getTestingRequirements()),
                JsonUtil.lines(p.getDeploymentRequirements()), JsonUtil.lines(p.getEvaluationCriteria()), progress, p.isTemplate(),
                p.isDemo(), p.isAiGenerated(), p.getCreatedAt(), p.getStartedAt(), milestones,
                submissionDtos.isEmpty() ? null : submissionDtos.get(0), submissionDtos);
    }

    private ProjectDtos.ProjectSubmissionDto toSubmissionDto(ProjectSubmission s) {
        return new ProjectDtos.ProjectSubmissionDto(s.getId(), s.getProject().getId(), s.getGithubUrl(), s.getDocumentationUrl(),
                s.getDeploymentUrl(), s.getNotes(), s.getStatus().name(), s.getAiFeedback(), s.getAiScore(),
                parseCoverage(s.getRequirementCoverage()), s.isDemo(), s.getSubmittedAt(), s.getReviewedAt());
    }

    public List<ProjectDtos.RequirementCoverage> parseCoverage(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return JsonUtil.mapper().readValue(json, new TypeReference<List<ProjectDtos.RequirementCoverage>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    private static int matchedKeywords(String requirement, String notesLower) {
        String cleaned = requirement.toLowerCase(Locale.ROOT).replaceAll("^fr\\d+\\s*:\\s*", "").replaceAll("[^a-z0-9\\s]", " ");
        Set<String> tokens = Arrays.stream(cleaned.split("\\s+"))
                .filter(t -> t.length() >= 5 && !STOP_WORDS.contains(t))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        int matched = 0;
        for (String token : tokens) {
            if (notesLower.contains(token)) {
                matched++;
            }
        }
        return matched;
    }

    private static boolean mentions(String text, String... keywords) {
        if (text == null) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (String k : keywords) {
            if (lower.contains(k)) {
                return true;
            }
        }
        return false;
    }

    private String uniqueSlug(String title) {
        String base = title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (base.length() > 60) {
            base = base.substring(0, 60);
        }
        if (base.isBlank()) {
            base = "project";
        }
        String slug;
        do {
            slug = base + "-" + Integer.toHexString(0x100000 + random.nextInt(0xEFFFFF));
        } while (projectRepository.findBySlug(slug).isPresent());
        return slug;
    }

    private String uniqueTitle(String title) {
        if (title.length() > 190) {
            return title.substring(0, 187) + "...";
        }
        return title;
    }

    private static String extractJson(String content) {
        int start = content.indexOf('{');
        int end = content.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalStateException("AI response did not contain JSON");
        }
        return content.substring(start, end + 1);
    }

    private static String required(JsonNode root, String field, int max) {
        String value = root.path(field).asText("").trim();
        if (value.isEmpty()) {
            throw new IllegalStateException("AI response missing " + field);
        }
        return value.length() > max ? value.substring(0, max) : value;
    }

    private static String text(JsonNode root, String field) {
        String value = root.path(field).asText("").trim();
        return value.isEmpty() ? null : value;
    }

    private static List<String> list(JsonNode root, String field) {
        List<String> out = new ArrayList<>();
        JsonNode node = root.path(field);
        if (node.isArray()) {
            node.forEach(n -> {
                String v = n.asText("").trim();
                if (!v.isEmpty()) {
                    out.add(v);
                }
            });
        }
        return out;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String safe(String s) {
        return s == null ? "not specified" : s;
    }

    private static String truncate(String v, int max) {
        return v.length() <= max ? v : v.substring(0, max - 1) + "…";
    }
}
