package com.skillbridge.service.impl;

import com.skillbridge.dto.CodingDtos;
import com.skillbridge.entity.CodingChallenge;
import com.skillbridge.entity.CodingSubmission;
import com.skillbridge.entity.CodingTestCase;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.enums.SubmissionStatus;
import com.skillbridge.exception.ApiException;
import com.skillbridge.integration.codeexecution.Judge0Language;
import com.skillbridge.repository.CodingChallengeRepository;
import com.skillbridge.repository.CodingSubmissionRepository;
import com.skillbridge.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Practical Coding Lab: challenge catalogue, custom runs and Judge0-backed submissions. */
@Service
public class CodingLabService {

    private final CodingChallengeRepository challengeRepository;
    private final CodingSubmissionRepository submissionRepository;
    private final CodeExecutionService executionService;
    private final SkillEvidenceService evidenceService;
    private final RateLimitService rateLimitService;
    private final ActivityTracker activityTracker;
    private final CurrentUserService currentUserService;

    public CodingLabService(CodingChallengeRepository challengeRepository, CodingSubmissionRepository submissionRepository,
                            CodeExecutionService executionService, SkillEvidenceService evidenceService,
                            RateLimitService rateLimitService, ActivityTracker activityTracker,
                            CurrentUserService currentUserService) {
        this.challengeRepository = challengeRepository;
        this.submissionRepository = submissionRepository;
        this.executionService = executionService;
        this.evidenceService = evidenceService;
        this.rateLimitService = rateLimitService;
        this.activityTracker = activityTracker;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public List<CodingDtos.ChallengeSummary> list(String category, String difficulty, String search) {
        StudentProfile profile = currentUserService.student();
        List<CodingSubmission> submissions = submissionRepository.findByStudentProfileIdOrderBySubmittedAtDesc(profile.getId());
        Set<Long> solved = new HashSet<>();
        Map<Long, Integer> attempts = new HashMap<>();
        for (CodingSubmission s : submissions) {
            attempts.merge(s.getChallenge().getId(), 1, Integer::sum);
            if (!s.isDemo() && s.getStatus() == SubmissionStatus.ACCEPTED) {
                solved.add(s.getChallenge().getId());
            }
        }
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return challengeRepository.findAllByOrderByIdAsc().stream()
                .filter(c -> category == null || category.isBlank() || c.getCategory().equalsIgnoreCase(category))
                .filter(c -> difficulty == null || difficulty.isBlank() || c.getDifficulty().name().equalsIgnoreCase(difficulty))
                .filter(c -> q.isEmpty() || c.getTitle().toLowerCase(Locale.ROOT).contains(q)
                        || c.getDescription().toLowerCase(Locale.ROOT).contains(q))
                .map(c -> toSummary(c, solved.contains(c.getId()), attempts.getOrDefault(c.getId(), 0)))
                .toList();
    }

    @Transactional(readOnly = true)
    public CodingDtos.ChallengeDetail get(Long id) {
        StudentProfile profile = currentUserService.student();
        CodingChallenge challenge = find(id);
        boolean solved = submissionRepository.countByStudentProfileIdAndChallengeIdAndStatus(profile.getId(), id, SubmissionStatus.ACCEPTED) > 0;
        int attempts = submissionRepository.findByStudentProfileIdAndChallengeIdOrderBySubmittedAtDesc(profile.getId(), id).size();
        List<CodingDtos.TestCaseDto> sample = challenge.getTestCases().stream().filter(tc -> !tc.isHidden())
                .map(tc -> new CodingDtos.TestCaseDto(tc.getOrderIndex(), tc.getInput(), tc.getExpectedOutput(), false, tc.getExplanation()))
                .toList();
        int hidden = (int) challenge.getTestCases().stream().filter(CodingTestCase::isHidden).count();
        List<String> languages = Arrays.stream(Judge0Language.values()).map(Judge0Language::key).toList();
        return new CodingDtos.ChallengeDetail(toSummary(challenge, solved, attempts), challenge.getDescription(), challenge.getInputFormat(),
                challenge.getOutputFormat(), challenge.getStarterCode(), challenge.getSolutionHint(), sample, hidden,
                challenge.getTestCases().size(), languages);
    }

    public CodingDtos.RunResponse run(CodingDtos.RunRequest request) {
        StudentProfile profile = currentUserService.student();
        rateLimitService.check("code:run:" + profile.getUser().getEmail(), 30, 60);
        CodeExecutionService.ExecutionOutcome outcome = executionService.runCustom(request.language(), request.code(), request.customInput());
        boolean demo = "DEMO_NOT_EXECUTED".equals(outcome.status());
        return new CodingDtos.RunResponse(demo ? "DEMO_NOT_EXECUTED" : outcome.status(),
                demo ? "Not executed (demo mode)" : outcome.statusLabel(), outcome.stdout(), outcome.stderr(),
                outcome.compileOutput(), outcome.timeMs(), outcome.memoryKb(), demo, outcome.message());
    }

    @Transactional
    public CodingDtos.SubmissionResult submit(Long challengeId, CodingDtos.RunRequest request) {
        StudentProfile profile = currentUserService.student();
        rateLimitService.check("code:submit:" + profile.getUser().getEmail(), 20, 60);
        CodingChallenge challenge = find(challengeId);
        String language = executionService.requireLanguage(request.language()).key();
        CodeExecutionService.EvaluationOutcome outcome = executionService.evaluate(challenge, language, request.code());

        CodingSubmission submission = new CodingSubmission();
        submission.setStudentProfile(profile);
        submission.setChallenge(challenge);
        submission.setLanguage(language);
        submission.setSourceCode(request.code());
        submission.setStatus(outcome.status());
        submission.setPassedTests(outcome.passedTests());
        submission.setTotalTests(outcome.totalTests());
        submission.setExecutionTimeMs(outcome.timeMs());
        submission.setMemoryKb(outcome.memoryKb());
        submission.setStdout(outcome.stdout());
        submission.setStderr(outcome.stderr());
        submission.setCompilerOutput(outcome.compilerOutput());
        submission.setFailureMessage(outcome.message());
        submission.setDemo(outcome.demo());
        submission.setSubmittedAt(Instant.now());
        submission = submissionRepository.save(submission);

        // Only genuinely executed submissions become practical evidence.
        if (!outcome.demo() && challenge.getSkill() != null && outcome.totalTests() > 0) {
            double score = outcome.passedTests() * 100d / outcome.totalTests();
            evidenceService.recordPractical(profile, challenge.getSkill(), score);
            activityTracker.touch(profile);
        }

        List<CodingDtos.TestCaseResultDto> tests = new ArrayList<>();
        for (CodeExecutionService.TestOutcome t : outcome.tests()) {
            if (t.hidden()) {
                tests.add(new CodingDtos.TestCaseResultDto(t.orderIndex(), true, t.passed(), null, null, null,
                        t.passed() ? "Passed (hidden test)" : "Failed (hidden test) — " + safe(t.statusLabel()), t.timeMs(),
                        t.passed() ? null : t.stderr(), t.passed() ? null : t.compileOutput()));
            } else {
                tests.add(new CodingDtos.TestCaseResultDto(t.orderIndex(), false, t.passed(), t.input(), t.expectedOutput(),
                        t.actualOutput(), t.statusLabel(), t.timeMs(), t.stderr(), t.compileOutput()));
            }
        }
        boolean accepted = outcome.status() == SubmissionStatus.ACCEPTED;
        return new CodingDtos.SubmissionResult(toDto(submission), tests, accepted, outcome.message(), outcome.demo());
    }

    @Transactional(readOnly = true)
    public List<CodingDtos.SubmissionDto> mySubmissions() {
        StudentProfile profile = currentUserService.student();
        return submissionRepository.findByStudentProfileIdOrderBySubmittedAtDesc(profile.getId()).stream().map(this::toDto).toList();
    }

    private CodingChallenge find(Long id) {
        return challengeRepository.findById(id).orElseThrow(() -> ApiException.notFound("Coding challenge not found"));
    }

    private CodingDtos.ChallengeSummary toSummary(CodingChallenge c, boolean solved, int attempts) {
        return new CodingDtos.ChallengeSummary(c.getId(), c.getSlug(), c.getTitle(), c.getDifficulty().name(), c.getCategory(),
                c.getPoints(), c.getPrimaryLanguage(), c.getSkill() != null ? c.getSkill().getName() : null,
                c.getSkill() != null ? c.getSkill().getCategory().name() : null, solved, attempts);
    }

    private CodingDtos.SubmissionDto toDto(CodingSubmission s) {
        return new CodingDtos.SubmissionDto(s.getId(), s.getChallenge().getId(), s.getChallenge().getTitle(), s.getLanguage(),
                s.getStatus().name(), s.getPassedTests(), s.getTotalTests(), s.getExecutionTimeMs(), s.getMemoryKb(),
                s.getStdout(), s.getStderr(), s.getCompilerOutput(), s.getFailureMessage(), s.getSourceCode(), s.isDemo(), s.getSubmittedAt());
    }

    private static String safe(String value) {
        return value == null ? "error" : value;
    }
}
