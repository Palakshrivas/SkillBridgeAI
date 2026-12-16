package com.skillbridge.service.impl;

import com.skillbridge.dto.AdminDtos;
import com.skillbridge.dto.SkillDtos;
import com.skillbridge.entity.CodingChallenge;
import com.skillbridge.entity.CodingTestCase;
import com.skillbridge.entity.Project;
import com.skillbridge.entity.Role;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.StudentSkill;
import com.skillbridge.entity.User;
import com.skillbridge.entity.enums.AssessmentStatus;
import com.skillbridge.entity.enums.Difficulty;
import com.skillbridge.entity.enums.RoleName;
import com.skillbridge.entity.enums.SimulationStatus;
import com.skillbridge.entity.enums.SubmissionStatus;
import com.skillbridge.exception.ApiException;
import com.skillbridge.repository.AIConversationRepository;
import com.skillbridge.repository.AssessmentRepository;
import com.skillbridge.repository.CodeReviewRepository;
import com.skillbridge.repository.CodingChallengeRepository;
import com.skillbridge.repository.CodingSubmissionRepository;
import com.skillbridge.repository.IndustrySimulationRepository;
import com.skillbridge.repository.LearningRoadmapRepository;
import com.skillbridge.repository.PortfolioProfileRepository;
import com.skillbridge.repository.ProgressReportRepository;
import com.skillbridge.repository.ProjectRepository;
import com.skillbridge.repository.ProjectSubmissionRepository;
import com.skillbridge.repository.RoleRepository;
import com.skillbridge.repository.SkillRepository;
import com.skillbridge.repository.StudentProfileRepository;
import com.skillbridge.repository.StudentSkillRepository;
import com.skillbridge.repository.UserRepository;
import com.skillbridge.security.CurrentUserService;
import com.skillbridge.util.LearningContentLibrary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final SkillRepository skillRepository;
    private final AssessmentRepository assessmentRepository;
    private final CodingChallengeRepository challengeRepository;
    private final CodingSubmissionRepository submissionRepository;
    private final ProjectRepository projectRepository;
    private final CodeReviewRepository codeReviewRepository;
    private final IndustrySimulationRepository simulationRepository;
    private final AIConversationRepository conversationRepository;
    private final ProjectSubmissionRepository projectSubmissionRepository;
    private final ProgressReportRepository progressReportRepository;
    private final PortfolioProfileRepository portfolioProfileRepository;
    private final LearningRoadmapRepository roadmapRepository;
    private final SkillGapService skillGapService;
    private final ReadinessService readinessService;
    private final CurrentUserService currentUserService;

    public AdminService(UserRepository userRepository, RoleRepository roleRepository, StudentProfileRepository studentProfileRepository,
                        StudentSkillRepository studentSkillRepository, SkillRepository skillRepository,
                        AssessmentRepository assessmentRepository, CodingChallengeRepository challengeRepository,
                        CodingSubmissionRepository submissionRepository, ProjectRepository projectRepository,
                        CodeReviewRepository codeReviewRepository, IndustrySimulationRepository simulationRepository,
                        AIConversationRepository conversationRepository, ProjectSubmissionRepository projectSubmissionRepository,
                        ProgressReportRepository progressReportRepository, PortfolioProfileRepository portfolioProfileRepository,
                        LearningRoadmapRepository roadmapRepository, SkillGapService skillGapService,
                        ReadinessService readinessService, CurrentUserService currentUserService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.skillRepository = skillRepository;
        this.assessmentRepository = assessmentRepository;
        this.challengeRepository = challengeRepository;
        this.submissionRepository = submissionRepository;
        this.projectRepository = projectRepository;
        this.codeReviewRepository = codeReviewRepository;
        this.simulationRepository = simulationRepository;
        this.conversationRepository = conversationRepository;
        this.projectSubmissionRepository = projectSubmissionRepository;
        this.progressReportRepository = progressReportRepository;
        this.portfolioProfileRepository = portfolioProfileRepository;
        this.roadmapRepository = roadmapRepository;
        this.skillGapService = skillGapService;
        this.readinessService = readinessService;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public AdminDtos.AdminStats stats() {
        List<StudentProfile> profiles = studentProfileRepository.findAllByOrderByCreatedAtDesc();
        List<AdminDtos.StudentRow> rows = new ArrayList<>();
        double readinessSum = 0;
        int assessedCount = 0;
        boolean demoPresent = false;
        for (StudentProfile p : profiles) {
            List<SkillDtos.SkillScoreDto> scores = skillGapService.skillScores(p);
            List<SkillDtos.SkillScoreDto> assessed = scores.stream().filter(s -> s.theoryEvidence() > 0 || s.practicalEvidence() > 0).toList();
            double theory = assessed.stream().filter(s -> s.theoryEvidence() > 0).mapToDouble(SkillDtos.SkillScoreDto::theoryScore).average().orElse(0);
            double practical = assessed.stream().filter(s -> s.practicalEvidence() > 0).mapToDouble(SkillDtos.SkillScoreDto::practicalScore).average().orElse(0);
            double readiness = readinessService.compute(p).overall();
            if (!assessed.isEmpty()) {
                assessedCount++;
                readinessSum += readiness;
            }
            User u = p.getUser();
            if (u.isDemo()) {
                demoPresent = true;
            }
            rows.add(new AdminDtos.StudentRow(p.getId(), u.getId(), u.getFullName(), u.getEmail(), p.getDegree(), p.getCollege(),
                    p.getBranch(), p.getSemester(), p.getCgpa(), p.getCareerGoal(),
                    ProfileService.splitList(p.getProgrammingLanguages()).toArray(String[]::new),
                    ProfileService.splitList(p.getTechnicalSkills()).toArray(String[]::new),
                    u.isEnabled(), u.getRoles().stream().map(r -> r.getName().name()).sorted().toList(), u.isDemo(),
                    !assessed.isEmpty(), SkillEvidenceService.round(readiness), SkillEvidenceService.round(theory),
                    SkillEvidenceService.round(practical), p.getCreatedAt()));
        }

        // Common skill gaps across all students (only rows backed by evidence).
        Map<String, double[]> agg = new LinkedHashMap<>(); // skill -> [theorySum, theoryN, practicalSum, practicalN, affected]
        Map<String, String[]> meta = new LinkedHashMap<>();
        for (StudentSkill row : studentSkillRepository.findAll()) {
            boolean hasEvidence = row.getTheoryEvidenceCount() > 0 || row.getPracticalEvidenceCount() > 0;
            if (!hasEvidence) {
                continue;
            }
            String name = row.getSkill().getName();
            double[] a = agg.computeIfAbsent(name, k -> new double[5]);
            meta.putIfAbsent(name, new String[]{row.getSkill().getCategory().name()});
            if (row.getTheoryEvidenceCount() > 0) {
                a[0] += row.getTheoryScore();
                a[1]++;
            }
            if (row.getPracticalEvidenceCount() > 0) {
                a[2] += row.getPracticalScore();
                a[3]++;
            }
            if (row.getGap() >= 15 || ("WEAK".equals(skillGapService.status(row)))) {
                a[4]++;
            }
        }
        List<AdminDtos.GapStat> gaps = new ArrayList<>();
        for (Map.Entry<String, double[]> e : agg.entrySet()) {
            double[] a = e.getValue();
            double theory = a[1] == 0 ? 0 : a[0] / a[1];
            double practical = a[3] == 0 ? 0 : a[2] / a[3];
            double gap = Math.max(0, theory - practical);
            gaps.add(new AdminDtos.GapStat(e.getKey(), meta.get(e.getKey())[0], SkillEvidenceService.round(theory),
                    SkillEvidenceService.round(practical), SkillEvidenceService.round(gap), (int) a[4]));
        }
        gaps.sort(Comparator.comparingInt(AdminDtos.GapStat::studentsAffected).reversed()
                .thenComparing(Comparator.comparingDouble(AdminDtos.GapStat::averageGap).reversed()));

        long totalAssessments = assessmentRepository.count();
        long completedAssessments = assessmentRepository.countByStatus(AssessmentStatus.COMPLETED);
        long totalStudents = rows.size();
        long activeStudents = rows.stream().filter(r -> r.assessed()).count();
        long totalSubmissions = submissionRepository.count();
        long accepted = submissionRepository.findAll().stream().filter(s -> !s.isDemo() && s.getStatus() == SubmissionStatus.ACCEPTED).count();
        long simulationsCompleted = simulationRepository.findAll().stream()
                .filter(s -> s.getStudentProfile() != null && s.getStatus() == SimulationStatus.COMPLETED).count();
        long projectsEvaluated = projectRepository.findAll().stream()
                .filter(p -> p.getStudentProfile() != null && p.getStatus() == com.skillbridge.entity.enums.ProjectStatus.EVALUATED).count();

        long projectsGenerated = projectRepository.findAll().stream()
                .filter(p -> !p.isTemplate() && p.getStudentProfile() != null).count();
        return new AdminDtos.AdminStats(userRepository.count(), totalStudents, activeStudents, totalAssessments, completedAssessments,
                totalSubmissions, accepted, challengeRepository.count(), projectsGenerated, projectsEvaluated,
                codeReviewRepository.count(), simulationsCompleted, conversationRepository.count(),
                assessedCount == 0 ? 0 : SkillEvidenceService.round(readinessSum / assessedCount),
                gaps.size() > 12 ? gaps.subList(0, 12) : gaps, rows, demoPresent);
    }

    @Transactional
    public AdminDtos.StudentRow updateUser(Long userId, AdminDtos.UpdateUserRequest request) {
        User user = userRepository.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        Role adminRole = roleRepository.findByName(RoleName.ADMIN).orElseThrow();
        boolean targetIsAdmin = user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ADMIN);
        boolean removesAdmin = targetIsAdmin && (request.roles() == null || !request.roles().contains("ADMIN"));
        if (!request.enabled() && user.getId().equals(currentUserService.user().getId())) {
            throw ApiException.badRequest("You cannot disable your own account");
        }
        if (removesAdmin && user.getId().equals(currentUserService.user().getId())) {
            throw ApiException.badRequest("You cannot remove your own admin role");
        }
        if (removesAdmin && userRepository.findAll().stream().filter(u -> u.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ADMIN)).count() <= 1) {
            throw ApiException.badRequest("At least one admin account must remain");
        }
        user.setEnabled(request.enabled());
        if (request.roles() != null && !request.roles().isEmpty()) {
            Set<Role> newRoles = new HashSet<>();
            for (String roleName : request.roles()) {
                RoleName parsed;
                try {
                    parsed = RoleName.valueOf(roleName.toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    throw ApiException.badRequest("Unknown role: " + roleName);
                }
                newRoles.add(roleRepository.findByName(parsed).orElseThrow(() -> ApiException.badRequest("Unknown role: " + roleName)));
            }
            user.getRoles().clear();
            user.getRoles().addAll(newRoles);
        }
        user = userRepository.save(user);
        StudentProfile p = studentProfileRepository.findByUserId(user.getId()).orElse(null);
        List<SkillDtos.SkillScoreDto> scores = p == null ? List.of() : skillGapService.skillScores(p);
        List<SkillDtos.SkillScoreDto> assessed = scores.stream().filter(s -> s.theoryEvidence() > 0 || s.practicalEvidence() > 0).toList();
        double theory = assessed.stream().filter(s -> s.theoryEvidence() > 0).mapToDouble(SkillDtos.SkillScoreDto::theoryScore).average().orElse(0);
        double practical = assessed.stream().filter(s -> s.practicalEvidence() > 0).mapToDouble(SkillDtos.SkillScoreDto::practicalScore).average().orElse(0);
        return new AdminDtos.StudentRow(p == null ? null : p.getId(), user.getId(), user.getFullName(), user.getEmail(),
                p == null ? null : p.getDegree(), p == null ? null : p.getCollege(), p == null ? null : p.getBranch(),
                p == null ? null : p.getSemester(), p == null ? null : p.getCgpa(), p == null ? null : p.getCareerGoal(),
                p == null ? new String[0] : ProfileService.splitList(p.getProgrammingLanguages()).toArray(String[]::new),
                p == null ? new String[0] : ProfileService.splitList(p.getTechnicalSkills()).toArray(String[]::new),
                user.isEnabled(), user.getRoles().stream().map(r -> r.getName().name()).sorted().toList(), user.isDemo(),
                !assessed.isEmpty(), p == null ? 0 : readinessService.compute(p).overall(), SkillEvidenceService.round(theory),
                SkillEvidenceService.round(practical), p == null ? null : p.getCreatedAt());
    }

    @Transactional
    public void deleteStudent(Long profileId) {
        StudentProfile profile = studentProfileRepository.findById(profileId)
                .orElseThrow(() -> ApiException.notFound("Student not found"));
        User user = profile.getUser();
        if (user.getId().equals(currentUserService.user().getId())) {
            throw ApiException.badRequest("You cannot delete your own account");
        }
        if (user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ADMIN)) {
            throw ApiException.badRequest("Admin accounts cannot be deleted here; remove the ADMIN role first");
        }
        if (user.isDemo()) {
            throw ApiException.badRequest("Demo accounts are labelled sample data and cannot be deleted — disable them instead");
        }
        // Remove every child record that references the student profile, in dependency order, before deleting the account.
        projectSubmissionRepository.deleteAll(projectSubmissionRepository.findByStudentProfileIdOrderBySubmittedAtDesc(profileId));
        projectSubmissionRepository.flush();
        List<Project> projects = projectRepository.findByStudentProfileIdOrderByCreatedAtDesc(profileId);
        for (Project project : projects) {
            projectRepository.delete(project);
        }
        projectRepository.flush();

        codeReviewRepository.deleteAll(codeReviewRepository.findByStudentProfileIdOrderByCreatedAtDesc(profileId));
        codeReviewRepository.flush();
        submissionRepository.deleteAll(submissionRepository.findByStudentProfileIdOrderBySubmittedAtDesc(profileId));
        submissionRepository.flush();
        simulationRepository.deleteAll(simulationRepository.findByStudentProfileIdOrderByCreatedAtDesc(profileId));
        simulationRepository.flush();
        conversationRepository.deleteAll(conversationRepository.findByStudentProfileIdOrderByUpdatedAtDesc(profileId));
        conversationRepository.flush();
        progressReportRepository.deleteAll(progressReportRepository.findByStudentProfileIdOrderByGeneratedAtDesc(profileId));
        progressReportRepository.flush();
        assessmentRepository.deleteAll(assessmentRepository.findByStudentProfileIdOrderByStartedAtDesc(profileId));
        assessmentRepository.flush();
        roadmapRepository.deleteAll(roadmapRepository.findByStudentProfileIdOrderByGeneratedAtDesc(profileId));
        roadmapRepository.flush();
        portfolioProfileRepository.findByStudentProfileId(profileId).ifPresent(p -> {
            portfolioProfileRepository.delete(p);
            portfolioProfileRepository.flush();
        });
        // StudentSkill rows are removed through the StudentProfile cascade when the profile is deleted below.

        // Re-fetch the user as managed in this transaction, then remove it (cascades to the profile and its skills).
        User managed = userRepository.findById(user.getId()).orElseThrow(() -> ApiException.notFound("User not found"));
        userRepository.delete(managed);
        userRepository.flush();
    }

    // ------------------------------------------------------------------ challenge management

    @Transactional(readOnly = true)
    public List<AdminDtos.ChallengeRow> listChallenges() {
        return challengeRepository.findAllByOrderByIdAsc().stream().map(this::toChallengeRow).toList();
    }

    public AdminDtos.ChallengeRow toChallengeRow(CodingChallenge c) {
        List<AdminDtos.TestCaseInput> tests = c.getTestCases().stream()
                .map(tc -> new AdminDtos.TestCaseInput(tc.getInput(), tc.getExpectedOutput(), tc.isHidden(), tc.getExplanation()))
                .toList();
        return new AdminDtos.ChallengeRow(c.getId(), c.getTitle(), c.getSlug(), c.getDescription(), c.getCategory(),
                c.getDifficulty().name(), c.getPrimaryLanguage(), c.getPoints(), c.getSkill() != null ? c.getSkill().getName() : null,
                c.getInputFormat(), c.getOutputFormat(), c.getStarterCode(), c.getSolutionHint(), tests,
                submissionRepository.countByChallengeId(c.getId()));
    }

    @Transactional
    public AdminDtos.ChallengeRow createChallenge(AdminDtos.ChallengeAdminRequest req) {
        CodingChallenge c = new CodingChallenge();
        applyChallenge(c, req, true);
        if (c.getTestCases().isEmpty()) {
            throw ApiException.badRequest("At least one test case is required so submissions can be judged");
        }
        return toChallengeRow(challengeRepository.save(c));
    }

    @Transactional
    public AdminDtos.ChallengeRow updateChallenge(Long id, AdminDtos.ChallengeAdminRequest req) {
        CodingChallenge c = challengeRepository.findById(id).orElseThrow(() -> ApiException.notFound("Challenge not found"));
        applyChallenge(c, req, false);
        if (c.getTestCases().isEmpty()) {
            throw ApiException.badRequest("At least one test case is required so submissions can be judged");
        }
        return toChallengeRow(challengeRepository.save(c));
    }

    @Transactional
    public void deleteChallenge(Long id) {
        CodingChallenge c = challengeRepository.findById(id).orElseThrow(() -> ApiException.notFound("Challenge not found"));
        if (submissionRepository.countByChallengeId(id) > 0) {
            throw ApiException.conflict("This challenge has submissions and cannot be deleted. Edit it instead.");
        }
        challengeRepository.delete(c);
    }

    private void applyChallenge(CodingChallenge c, AdminDtos.ChallengeAdminRequest req, boolean creating) {
        c.setTitle(req.title().trim());
        String slug = req.slug() == null || req.slug().isBlank()
                ? req.title().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "")
                : req.slug().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        challengeRepository.findBySlug(slug).ifPresent(existing -> {
            if (creating || !existing.getId().equals(c.getId())) {
                throw ApiException.conflict("A challenge with slug '" + slug + "' already exists");
            }
        });
        c.setSlug(slug);
        c.setDescription(req.description());
        c.setCategory(req.category() == null || req.category().isBlank() ? "General" : req.category().trim());
        try {
            c.setDifficulty(req.difficulty() == null ? Difficulty.MEDIUM : Difficulty.valueOf(req.difficulty().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Difficulty must be EASY, MEDIUM or HARD");
        }
        c.setPrimaryLanguage(req.primaryLanguage() == null || req.primaryLanguage().isBlank() ? "java" : req.primaryLanguage().trim().toLowerCase(Locale.ROOT));
        c.setStarterCode(req.starterCode());
        c.setSolutionHint(req.solutionHint());
        c.setPoints(req.points() == null || req.points() <= 0 ? 10 : req.points());
        c.setInputFormat(req.inputFormat());
        c.setOutputFormat(req.outputFormat());
        if (req.skill() != null && !req.skill().isBlank()) {
            c.setSkill(skillRepository.findByNameIgnoreCase(req.skill().trim())
                    .orElseThrow(() -> ApiException.badRequest("Unknown skill: " + req.skill())));
        }
        if (req.testCases() != null) {
            c.getTestCases().clear();
            int i = 0;
            for (AdminDtos.TestCaseInput tc : req.testCases()) {
                CodingTestCase entity = new CodingTestCase();
                entity.setChallenge(c);
                entity.setOrderIndex(i++);
                entity.setInput(tc.input());
                entity.setExpectedOutput(tc.expectedOutput());
                entity.setHidden(tc.hidden());
                entity.setExplanation(tc.explanation());
                c.getTestCases().add(entity);
            }
        }
    }

    // ------------------------------------------------------------------ learning content

    @Transactional(readOnly = true)
    public List<Map<String, Object>> contentOverview() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (var skill : skillRepository.findAll()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("skillId", skill.getId());
            row.put("skill", skill.getName());
            row.put("category", skill.getCategory().name());
            row.put("description", skill.getDescription());
            List<Map<String, Object>> exercises = new ArrayList<>();
            for (LearningContentLibrary.Exercise ex : LearningContentLibrary.exercisesFor(skill.getName())) {
                Map<String, Object> e = new LinkedHashMap<>();
                e.put("title", ex.title());
                e.put("description", ex.description());
                e.put("type", ex.type().name());
                e.put("hours", ex.hours());
                e.put("resourceUrl", ex.resourceUrl());
                exercises.add(e);
            }
            row.put("exercises", exercises);
            row.put("challengeCount", challengeRepository.findAll().stream()
                    .filter(ch -> ch.getSkill() != null && ch.getSkill().getId().equals(skill.getId())).count());
            out.add(row);
        }
        out.sort(Comparator.comparing(m -> String.valueOf(m.get("skill"))));
        return out;
    }
}
