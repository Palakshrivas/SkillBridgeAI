package com.skillbridge.service.impl;

import com.skillbridge.dto.AssessmentDtos;
import com.skillbridge.dto.SkillDtos;
import com.skillbridge.entity.Assessment;
import com.skillbridge.entity.AssessmentQuestion;
import com.skillbridge.entity.AssessmentResult;
import com.skillbridge.entity.Skill;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.enums.AssessmentSection;
import com.skillbridge.entity.enums.AssessmentStatus;
import com.skillbridge.entity.enums.AssessmentType;
import com.skillbridge.exception.ApiException;
import com.skillbridge.repository.AssessmentRepository;
import com.skillbridge.repository.AssessmentResultRepository;
import com.skillbridge.repository.SkillRepository;
import com.skillbridge.security.CurrentUserService;
import com.skillbridge.util.JsonUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AssessmentService {

    private final AssessmentRepository assessmentRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final SkillRepository skillRepository;
    private final AssessmentBank bank;
    private final SkillEvidenceService evidenceService;
    private final SkillGapService skillGapService;
    private final RoadmapService roadmapService;
    private final ReadinessService readinessService;
    private final ActivityTracker activityTracker;
    private final CurrentUserService currentUserService;

    public AssessmentService(AssessmentRepository assessmentRepository, AssessmentResultRepository assessmentResultRepository,
                             SkillRepository skillRepository, AssessmentBank bank, SkillEvidenceService evidenceService,
                             SkillGapService skillGapService, RoadmapService roadmapService, ReadinessService readinessService,
                             ActivityTracker activityTracker, CurrentUserService currentUserService) {
        this.assessmentRepository = assessmentRepository;
        this.assessmentResultRepository = assessmentResultRepository;
        this.skillRepository = skillRepository;
        this.bank = bank;
        this.evidenceService = evidenceService;
        this.skillGapService = skillGapService;
        this.roadmapService = roadmapService;
        this.readinessService = readinessService;
        this.activityTracker = activityTracker;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public AssessmentDtos.AssessmentDetail start(AssessmentType type) {
        StudentProfile profile = currentUserService.student();
        for (Assessment existing : assessmentRepository.findByStudentProfileIdOrderByStartedAtDesc(profile.getId())) {
            if (existing.getStatus() == AssessmentStatus.IN_PROGRESS && existing.getType() == type) {
                return toDetail(existing, type == AssessmentType.DIAGNOSTIC);
            }
        }
        Assessment assessment = createAssessment(profile, type, false);
        return toDetail(assessment, true);
    }

    /** Builds and persists a fresh assessment instance from the question bank. */
    @Transactional
    public Assessment createAssessment(StudentProfile profile, AssessmentType type, boolean demo) {
        Assessment assessment = new Assessment();
        assessment.setStudentProfile(profile);
        assessment.setType(type);
        assessment.setStatus(AssessmentStatus.IN_PROGRESS);
        assessment.setStartedAt(Instant.now());
        assessment.setDemo(demo);
        assessmentRepository.save(assessment);

        int order = 0;
        for (AssessmentBank.QuestionSpec spec : bank.questions(type)) {
            AssessmentQuestion question = new AssessmentQuestion();
            question.setAssessment(assessment);
            question.setOrderIndex(order++);
            question.setSection(spec.section());
            question.setPrompt(spec.prompt());
            question.setOptions(spec.options() == null ? null : JsonUtil.toJson(spec.options()));
            question.setCorrectOption(spec.correctOption());
            question.setExpectedAnswer(spec.rubric());
            question.setPoints(spec.points());
            question.setDifficulty(spec.difficulty());
            question.setSkill(skillRepository.findByNameIgnoreCase(spec.skillName()).orElse(null));
            assessment.getQuestions().add(question);
        }
        return assessmentRepository.save(assessment);
    }

    @Transactional(readOnly = true)
    public List<AssessmentDtos.AssessmentSummary> listMine() {
        StudentProfile profile = currentUserService.student();
        return assessmentRepository.findByStudentProfileIdOrderByStartedAtDesc(profile.getId()).stream()
                .map(this::toSummary).toList();
    }

    @Transactional
    public AssessmentDtos.AssessmentDetail getMine(Long id) {
        StudentProfile profile = currentUserService.student();
        Assessment assessment = assessmentRepository.findByIdAndStudentProfileId(id, profile.getId())
                .orElseThrow(() -> ApiException.notFound("Assessment not found"));
        return toDetail(assessment, true);
    }

    @Transactional
    public AssessmentDtos.ResultResponse submit(Long id, Map<Long, String> answers) {
        StudentProfile profile = currentUserService.student();
        Assessment assessment = assessmentRepository.findByIdAndStudentProfileId(id, profile.getId())
                .orElseThrow(() -> ApiException.notFound("Assessment not found"));
        return gradeAndFinalize(profile, assessment, answers);
    }

    /** Profile-aware variant used by the demo-data seeder. */
    @Transactional
    public AssessmentDtos.ResultResponse submitFor(StudentProfile profile, Long id, Map<Long, String> answers) {
        Assessment assessment = assessmentRepository.findByIdAndStudentProfileId(id, profile.getId())
                .orElseThrow(() -> ApiException.notFound("Assessment not found"));
        return gradeAndFinalize(profile, assessment, answers);
    }

    private AssessmentDtos.ResultResponse gradeAndFinalize(StudentProfile profile, Assessment assessment, Map<Long, String> answers) {
        if (assessment.getStatus() == AssessmentStatus.COMPLETED) {
            throw ApiException.badRequest("This assessment has already been submitted");
        }
        Map<Long, String> safeAnswers = answers == null ? Map.of() : answers;

        int theoryEarned = 0, theoryPossible = 0, theoryCorrect = 0, theoryTotal = 0;
        int practicalEarned = 0, practicalPossible = 0;

        for (AssessmentQuestion question : assessment.getQuestions()) {
            String answer = safeAnswers.get(question.getId());
            if (answer == null || answer.isBlank()) {
                question.setAnswered(false);
                question.setAwardedPoints(0);
                continue;
            }
            question.setStudentAnswer(answer.trim());
            question.setAnswered(true);
            double ratio;
            if (question.getSection() == AssessmentSection.THEORY) {
                boolean correct = question.getCorrectOption() != null
                        && String.valueOf(question.getCorrectOption()).equals(answer.trim());
                ratio = correct ? 1d : 0d;
                if (correct) {
                    theoryCorrect++;
                }
                theoryTotal++;
                theoryEarned += correct ? question.getPoints() : 0;
                theoryPossible += question.getPoints();
            } else {
                ratio = rubricCoverage(answer, question.getExpectedAnswer());
                int awarded = (int) Math.round(question.getPoints() * ratio);
                practicalEarned += awarded;
                practicalPossible += question.getPoints();
            }
            question.setAwardedPoints((int) Math.round(question.getPoints() * ratio));

            Skill skill = question.getSkill();
            if (skill != null) {
                if (question.getSection() == AssessmentSection.THEORY) {
                    evidenceService.recordTheory(profile, skill, ratio * 100d);
                } else {
                    evidenceService.recordPractical(profile, skill, ratio * 100d);
                }
            }
        }

        double theoryScore = theoryPossible == 0 ? 0d : SkillEvidenceService.round(theoryEarned * 100d / theoryPossible);
        double practicalScore = practicalPossible == 0 ? 0d : SkillEvidenceService.round(practicalEarned * 100d / practicalPossible);

        assessment.setTheoryScore(theoryScore);
        assessment.setPracticalScore(practicalScore);
        assessment.setStatus(AssessmentStatus.COMPLETED);
        assessment.setCompletedAt(Instant.now());
        assessmentRepository.save(assessment);

        // Recompute the evidence-based gap report and persist it with the result.
        SkillDtos.SkillGapReport report = skillGapService.analyze(profile);

        AssessmentResult result = new AssessmentResult();
        result.setAssessment(assessment);
        result.setTheoryScore(theoryScore);
        result.setPracticalScore(practicalScore);
        result.setGapScore(report.theoryToPracticeGap());
        result.setStrongestSkills(report.strongest().stream().map(SkillDtos.SkillScoreDto::name).reduce((a, b) -> a + ", " + b).orElse(""));
        result.setWeakestSkills(report.weakest().stream().map(SkillDtos.SkillScoreDto::name).reduce((a, b) -> a + ", " + b).orElse(""));
        result.setMissingIndustrySkills(JsonUtil.toJson(report.missingIndustrySkills()));
        result.setRecommendedExercises(JsonUtil.toJson(report.recommendedExercises()));
        result.setRecommendedProjects(JsonUtil.toJson(report.recommendedProjects()));
        result.setRoadmapSummary(String.join("\n", report.priorities()));
        result.setGeneratedAt(Instant.now());
        result = assessmentResultRepository.save(result);
        assessment.setResult(result);
        assessmentRepository.save(assessment);

        skillGapService.storeNarrative(result, report, profile);

        // Feedback loop: gap report -> personalized roadmap -> readiness snapshot.
        roadmapService.generateFor(profile, null);
        readinessService.generateReport(profile, (assessment.getType() == AssessmentType.FINAL ? "Final assessment" : "Diagnostic assessment") + " completed", false);
        activityTracker.touch(profile);

        return toResultResponse(assessment);
    }

    @Transactional(readOnly = true)
    public AssessmentDtos.ResultResponse getResult(Long id) {
        StudentProfile profile = currentUserService.student();
        Assessment assessment = assessmentRepository.findByIdAndStudentProfileId(id, profile.getId())
                .orElseThrow(() -> ApiException.notFound("Assessment not found"));
        if (assessment.getResult() == null) {
            throw ApiException.notFound("This assessment has not been completed yet");
        }
        return toResultResponse(assessment);
    }

    public AssessmentDtos.ResultResponse toResultResponse(Assessment assessment) {
        AssessmentResult result = assessment.getResult();
        int theoryCorrect = 0, theoryTotal = 0, practicalEarned = 0, practicalPossible = 0;
        for (AssessmentQuestion q : assessment.getQuestions()) {
            if (q.getSection() == AssessmentSection.THEORY) {
                theoryTotal++;
                if (q.getAwardedPoints() != null && q.getAwardedPoints() >= q.getPoints()) {
                    theoryCorrect++;
                }
            } else {
                practicalPossible += q.getPoints();
                practicalEarned += q.getAwardedPoints() == null ? 0 : q.getAwardedPoints();
            }
        }
        StudentProfile profile = assessment.getStudentProfile();
        List<SkillDtos.SkillScoreDto> breakdown = skillGapService.skillScores(profile).stream()
                .filter(s -> s.theoryEvidence() > 0 || s.practicalEvidence() > 0).toList();
        return new AssessmentDtos.ResultResponse(
                assessment.getId(), assessment.getType().name(), result.getTheoryScore(), result.getPracticalScore(),
                result.getGapScore(), JsonUtil.toStringList(result.getStrongestSkills()), JsonUtil.toStringList(result.getWeakestSkills()),
                JsonUtil.toStringList(result.getMissingIndustrySkills()), JsonUtil.toStringList(result.getRecommendedExercises()),
                JsonUtil.toStringList(result.getRecommendedProjects()), result.getRoadmapSummary(), result.getNarrative(),
                result.isAiGenerated(), result.isDemo(), result.getGeneratedAt(),
                theoryCorrect, theoryTotal, practicalEarned, practicalPossible, breakdown);
    }

    private AssessmentDtos.AssessmentSummary toSummary(Assessment a) {
        int answered = (int) a.getQuestions().stream().filter(AssessmentQuestion::isAnswered).count();
        Double gap = a.getResult() != null ? a.getResult().getGapScore() : null;
        return new AssessmentDtos.AssessmentSummary(a.getId(), a.getType().name(), a.getStatus().name(), a.getStartedAt(),
                a.getCompletedAt(), a.getTheoryScore(), a.getPracticalScore(), gap, a.getQuestions().size(), answered, a.isDemo());
    }

    private AssessmentDtos.AssessmentDetail toDetail(Assessment a, boolean includeAnswers) {
        List<AssessmentDtos.TheoryQuestionDto> theory = new ArrayList<>();
        List<AssessmentDtos.PracticalQuestionDto> practical = new ArrayList<>();
        boolean completed = a.getStatus() == AssessmentStatus.COMPLETED;
        for (AssessmentQuestion q : a.getQuestions()) {
            if (q.getSection() == AssessmentSection.THEORY) {
                theory.add(new AssessmentDtos.TheoryQuestionDto(q.getId(), q.getOrderIndex(), q.getPrompt(),
                        JsonUtil.toStringList(q.getOptions()), q.getSkill() != null ? q.getSkill().getName() : null,
                        q.getSkill() != null ? q.getSkill().getCategory().name() : null, q.getDifficulty().name(), q.getPoints(),
                        includeAnswers ? q.getStudentAnswer() : null, completed ? q.getAwardedPoints() : null, q.isAnswered()));
            } else {
                // The grading rubric is only revealed after submission.
                List<String> rubric = completed && q.getExpectedAnswer() != null
                        ? java.util.Arrays.asList(q.getExpectedAnswer().split(";")) : List.of();
                practical.add(new AssessmentDtos.PracticalQuestionDto(q.getId(), q.getOrderIndex(), q.getPrompt(), rubric,
                        q.getSkill() != null ? q.getSkill().getName() : null,
                        q.getSkill() != null ? q.getSkill().getCategory().name() : null, q.getDifficulty().name(), q.getPoints(),
                        includeAnswers ? q.getStudentAnswer() : null, completed ? q.getAwardedPoints() : null, q.isAnswered()));
            }
        }
        return new AssessmentDtos.AssessmentDetail(toSummary(a), theory, practical,
                "Theory questions are graded automatically. Practical tasks are graded by deterministic rubric coverage of the key concepts in your answer (synonyms accepted); no AI is used for scoring.");
    }

    /** Deterministic rubric grading: groups separated by ';', synonyms by '|'. Returns coverage ratio 0..1. */
    public static double rubricCoverage(String answer, String rubric) {
        if (answer == null || answer.isBlank() || rubric == null || rubric.isBlank()) {
            return 0d;
        }
        String normalized = answer.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        String[] groups = rubric.split(";");
        int matched = 0;
        for (String group : groups) {
            for (String alt : group.split("\\|")) {
                String needle = alt.trim().toLowerCase(Locale.ROOT);
                if (!needle.isEmpty() && normalized.contains(needle)) {
                    matched++;
                    break;
                }
            }
        }
        return groups.length == 0 ? 0d : matched / (double) groups.length;
    }

    /** Helper used by the demo-data seeder to answer a question deterministically. */
    public static Map<Long, String> modelAnswers(Assessment assessment, boolean correctTheory, boolean fullPractical) {
        Map<Long, String> answers = new LinkedHashMap<>();
        for (AssessmentQuestion q : assessment.getQuestions()) {
            if (q.getSection() == AssessmentSection.THEORY) {
                if (correctTheory || q.getOrderIndex() % 4 != 0) {
                    answers.put(q.getId(), String.valueOf(q.getCorrectOption()));
                }
            } else if (fullPractical) {
                answers.put(q.getId(), "Reference answer covering: " + (q.getExpectedAnswer() == null ? "" : q.getExpectedAnswer().replace(";", ", ").replace("|", " / ")));
            } else if (q.getOrderIndex() % 2 == 0) {
                String rubric = q.getExpectedAnswer();
                String[] groups = rubric.split(";");
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < Math.max(1, groups.length / 2); i++) {
                    sb.append(groups[i].split("\\|")[0]).append(". ");
                }
                answers.put(q.getId(), sb.toString());
            }
        }
        return answers;
    }
}
