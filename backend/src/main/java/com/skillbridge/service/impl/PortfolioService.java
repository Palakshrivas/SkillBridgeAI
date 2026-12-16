package com.skillbridge.service.impl;

import com.skillbridge.dto.PortfolioDtos;
import com.skillbridge.dto.SkillDtos;
import com.skillbridge.entity.Assessment;
import com.skillbridge.entity.CodeReview;
import com.skillbridge.entity.CodingSubmission;
import com.skillbridge.entity.PortfolioProfile;
import com.skillbridge.entity.Project;
import com.skillbridge.entity.ProjectSubmission;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.enums.AssessmentStatus;
import com.skillbridge.entity.enums.ProjectStatus;
import com.skillbridge.entity.enums.SubmissionStatus;
import com.skillbridge.exception.ApiException;
import com.skillbridge.repository.AssessmentRepository;
import com.skillbridge.repository.CodeReviewRepository;
import com.skillbridge.repository.CodingSubmissionRepository;
import com.skillbridge.repository.PortfolioProfileRepository;
import com.skillbridge.repository.ProjectRepository;
import com.skillbridge.repository.ProjectSubmissionRepository;
import com.skillbridge.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Student Portfolio with privacy controls and a public, shareable view. */
@Service
public class PortfolioService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy").withZone(ZoneOffset.UTC);

    private final PortfolioProfileRepository portfolioRepository;
    private final ProjectRepository projectRepository;
    private final ProjectSubmissionRepository projectSubmissionRepository;
    private final CodeReviewRepository codeReviewRepository;
    private final AssessmentRepository assessmentRepository;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final SkillGapService skillGapService;
    private final ReadinessService readinessService;
    private final CurrentUserService currentUserService;

    public PortfolioService(PortfolioProfileRepository portfolioRepository, ProjectRepository projectRepository,
                            ProjectSubmissionRepository projectSubmissionRepository, CodeReviewRepository codeReviewRepository,
                            AssessmentRepository assessmentRepository, CodingSubmissionRepository codingSubmissionRepository,
                            SkillGapService skillGapService, ReadinessService readinessService, CurrentUserService currentUserService) {
        this.portfolioRepository = portfolioRepository;
        this.projectRepository = projectRepository;
        this.projectSubmissionRepository = projectSubmissionRepository;
        this.codeReviewRepository = codeReviewRepository;
        this.assessmentRepository = assessmentRepository;
        this.codingSubmissionRepository = codingSubmissionRepository;
        this.skillGapService = skillGapService;
        this.readinessService = readinessService;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public PortfolioDtos.PortfolioResponse getMine() {
        StudentProfile profile = currentUserService.student();
        return build(profile, getOrCreate(profile), false);
    }

    @Transactional(readOnly = true)
    public PortfolioDtos.PortfolioResponse getPublic(String slug) {
        PortfolioProfile portfolio = portfolioRepository.findBySlug(slug)
                .filter(PortfolioProfile::isPublicVisible)
                .orElseThrow(() -> ApiException.notFound("This portfolio is private or does not exist"));
        return build(portfolio.getStudentProfile(), portfolio, true);
    }

    @Transactional
    public PortfolioDtos.PortfolioResponse update(PortfolioDtos.PortfolioUpdateRequest request) {
        StudentProfile profile = currentUserService.student();
        PortfolioProfile portfolio = getOrCreate(profile);
        portfolio.setHeadline(request.headline().trim());
        portfolio.setAbout(request.about() == null || request.about().isBlank() ? null : request.about().trim());
        portfolio.setGithubUsername(request.githubUsername() == null || request.githubUsername().isBlank() ? null : request.githubUsername().trim());
        portfolio.setLinkedinUrl(request.linkedinUrl() == null || request.linkedinUrl().isBlank() ? null : request.linkedinUrl().trim());
        portfolio.setPublicVisible(request.publicVisible());
        portfolio.setShowEmail(request.showEmail());
        portfolio.setShowProjects(request.showProjects());
        portfolio.setShowScores(request.showScores());
        portfolioRepository.save(portfolio);
        return build(profile, portfolio, false);
    }

    private PortfolioProfile getOrCreate(StudentProfile profile) {
        return portfolioRepository.findByStudentProfileId(profile.getId()).orElseGet(() -> {
            PortfolioProfile p = new PortfolioProfile();
            p.setStudentProfile(profile);
            String base = profile.getUser().getFullName().toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
            p.setSlug((base.isBlank() ? "student" : base) + "-" + profile.getId());
            p.setHeadline(profile.getCareerGoal() != null ? "Aspiring " + profile.getCareerGoal() : "Aspiring software developer");
            return portfolioRepository.save(p);
        });
    }

    private PortfolioDtos.PortfolioResponse build(StudentProfile profile, PortfolioProfile portfolio, boolean publicView) {
        Long profileId = profile.getId();
        List<SkillDtos.SkillScoreDto> scores = skillGapService.skillScores(profile);
        List<SkillDtos.SkillScoreDto> verified = scores.stream()
                .filter(s -> s.practicalEvidence() >= 1 && s.practicalScore() >= 60).toList();

        double readiness = readinessService.compute(profile).overall();

        // Projects + latest submission metadata
        List<PortfolioDtos.PortfolioProject> projectDtos = new ArrayList<>();
        List<Project> ownProjects = projectRepository.findByStudentProfileIdOrderByCreatedAtDesc(profileId).stream()
                .filter(p -> !p.isTemplate()).toList();
        for (Project p : ownProjects) {
            var latest = projectSubmissionRepository.findFirstByProjectIdOrderBySubmittedAtDesc(p.getId());
            int total = p.getMilestones().size();
            int done = (int) p.getMilestones().stream().filter(m -> m.getStatus() == com.skillbridge.entity.enums.MilestoneStatus.COMPLETED).count();
            projectDtos.add(new PortfolioDtos.PortfolioProject(p.getId(), p.getTitle(), p.getCategory().name(), p.getDifficulty().name(),
                    p.getStatus().name(), total == 0 ? 0 : (int) Math.round(done * 100d / total),
                    latest.map(ProjectSubmission::getGithubUrl).orElse(null),
                    latest.map(ProjectSubmission::getDeploymentUrl).orElse(null),
                    latest.map(ProjectSubmission::getAiScore).orElse(null),
                    p.getStatus() == ProjectStatus.EVALUATED));
        }

        // Achievements from real records only
        List<PortfolioDtos.PortfolioAchievement> achievements = new ArrayList<>();
        List<CodingSubmission> codingSubs = codingSubmissionRepository.findByStudentProfileIdOrderBySubmittedAtDesc(profileId).stream()
                .filter(s -> !s.isDemo()).toList();
        long accepted = codingSubs.stream().filter(s -> s.getStatus() == SubmissionStatus.ACCEPTED).count();
        if (accepted > 0) {
            Instant latestAccepted = codingSubs.stream().filter(s -> s.getStatus() == SubmissionStatus.ACCEPTED)
                    .map(CodingSubmission::getSubmittedAt).max(Comparator.naturalOrder()).orElse(Instant.now());
            achievements.add(new PortfolioDtos.PortfolioAchievement("Solved " + accepted + " coding challenge" + (accepted == 1 ? "" : "s"),
                    "Accepted submissions evaluated against public and hidden test cases.", DATE.format(latestAccepted), "coding"));
        }
        List<CodeReview> reviews = codeReviewRepository.findByStudentProfileIdOrderByCreatedAtDesc(profileId);
        if (!reviews.isEmpty()) {
            CodeReview best = reviews.stream().max(Comparator.comparingDouble(CodeReview::getOverallScore)).orElse(reviews.get(0));
            achievements.add(new PortfolioDtos.PortfolioAchievement("Code review score " + best.getOverallScore() + "/100",
                    "Best reviewed snippet: " + best.getTitle(), DATE.format(best.getCreatedAt()), "review"));
        }
        List<Assessment> assessments = assessmentRepository.findByStudentProfileIdOrderByStartedAtDesc(profileId).stream()
                .filter(a -> a.getStatus() == AssessmentStatus.COMPLETED && a.getResult() != null).toList();
        for (Assessment a : assessments) {
            achievements.add(new PortfolioDtos.PortfolioAchievement(
                    (a.getType().name().equals("FINAL") ? "Final" : "Diagnostic") + " practical assessment completed",
                    "Theory " + a.getResult().getTheoryScore() + "/100 · Practical " + a.getResult().getPracticalScore()
                            + "/100 · Theory-to-practice gap " + a.getResult().getGapScore(),
                    DATE.format(a.getCompletedAt()), "assessment"));
        }
        for (Project p : ownProjects) {
            var latest = projectSubmissionRepository.findFirstByProjectIdOrderBySubmittedAtDesc(p.getId());
            if (latest.isPresent() && latest.get().getAiScore() != null) {
                ProjectSubmission s = latest.get();
                achievements.add(new PortfolioDtos.PortfolioAchievement("Project evaluated: " + p.getTitle(),
                        "Requirement-coverage rubric score " + s.getAiScore() + "/100 (milestones, artifacts and submission notes).",
                        DATE.format(s.getReviewedAt() != null ? s.getReviewedAt() : s.getSubmittedAt()), "project"));
            }
        }

        boolean hideScores = publicView && !portfolio.isShowScores();
        boolean hideProjects = publicView && !portfolio.isShowProjects();
        List<PortfolioDtos.AssessmentRecord> assessmentRecords = hideScores ? List.of() : assessments.stream()
                .map(a -> new PortfolioDtos.AssessmentRecord(a.getId(), a.getType().name(), a.getResult().getTheoryScore(),
                        a.getResult().getPracticalScore(), a.getResult().getGapScore(), a.getCompletedAt())).toList();

        return new PortfolioDtos.PortfolioResponse(
                portfolio.getSlug(), profile.getUser().getFullName(),
                (publicView && !portfolio.isShowEmail()) ? null : profile.getUser().getEmail(),
                profile.getDegree(), profile.getCollege(), profile.getBranch(), profile.getSemester(), profile.getCgpa(),
                profile.getCareerGoal(), ProfileService.splitList(profile.getProgrammingLanguages()),
                ProfileService.splitList(profile.getTechnicalSkills()),
                portfolio.getHeadline(), portfolio.getAbout(), portfolio.getGithubUsername(), portfolio.getLinkedinUrl(),
                portfolio.isPublicVisible(), portfolio.isShowEmail(), portfolio.isShowProjects(), portfolio.isShowScores(),
                profile.getUser().isDemo(), hideScores ? 0 : SkillEvidenceService.round(readiness),
                hideScores ? List.of() : verified, hideProjects ? List.of() : projectDtos, hideScores ? List.of() : achievements,
                assessmentRecords, "/portfolio/" + portfolio.getSlug(), portfolio.getUpdatedAt());
    }
}
