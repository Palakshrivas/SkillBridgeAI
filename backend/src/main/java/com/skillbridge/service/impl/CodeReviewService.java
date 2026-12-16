package com.skillbridge.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.skillbridge.dto.CodeReviewDtos;
import com.skillbridge.entity.CodeReview;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.exception.ApiException;
import com.skillbridge.integration.ai.AiChatMessage;
import com.skillbridge.integration.ai.AiResult;
import com.skillbridge.integration.ai.AiService;
import com.skillbridge.repository.CodeReviewRepository;
import com.skillbridge.security.CurrentUserService;
import com.skillbridge.util.JsonUtil;
import com.skillbridge.util.StaticCodeAnalyzer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * AI Code Review. Deterministic static-analysis scores are always computed locally.
 * When a live LLM is configured, its narrative findings are merged and flagged as source = AI.
 * Automated test execution is reported separately (and never claimed if not run).
 */
@Service
public class CodeReviewService {

    private static final Map<String, Double> SEVERITY_DEDUCTION = Map.of("HIGH", 20.0, "MEDIUM", 10.0, "LOW", 4.0, "INFO", 0.0);

    private final CodeReviewRepository codeReviewRepository;
    private final SkillEvidenceService evidenceService;
    private final AiService aiService;
    private final RateLimitService rateLimitService;
    private final ActivityTracker activityTracker;
    private final CurrentUserService currentUserService;

    public CodeReviewService(CodeReviewRepository codeReviewRepository, SkillEvidenceService evidenceService, AiService aiService,
                             RateLimitService rateLimitService, ActivityTracker activityTracker, CurrentUserService currentUserService) {
        this.codeReviewRepository = codeReviewRepository;
        this.evidenceService = evidenceService;
        this.aiService = aiService;
        this.rateLimitService = rateLimitService;
        this.activityTracker = activityTracker;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public CodeReviewDtos.CodeReviewResponse review(CodeReviewDtos.CodeReviewRequest request) {
        return reviewFor(currentUserService.student(), request);
    }

    /** Profile-aware variant used by the demo-data seeder. */
    @Transactional
    public CodeReviewDtos.CodeReviewResponse reviewFor(StudentProfile profile, CodeReviewDtos.CodeReviewRequest request) {
        return reviewFor(profile, request, true);
    }

    /** allowAi = false keeps seeded demo data deterministic even when a live AI provider is configured. */
    @Transactional
    public CodeReviewDtos.CodeReviewResponse reviewFor(StudentProfile profile, CodeReviewDtos.CodeReviewRequest request, boolean allowAi) {
        rateLimitService.check("ai:review:" + profile.getUser().getEmail(), 15, 60);
        String language = normalizeLanguage(request.language());

        StaticCodeAnalyzer.Analysis analysis = StaticCodeAnalyzer.analyze(language, request.code());

        Map<String, Double> scores = new LinkedHashMap<>();
        for (String key : List.of("correctness", "readability", "naming", "errorHandling", "structure", "performance", "security")) {
            scores.put(key, 100d);
        }
        for (StaticCodeAnalyzer.Finding f : analysis.findings()) {
            String key = dimensionFor(f.category());
            double deduction = SEVERITY_DEDUCTION.getOrDefault(f.severity(), 0d);
            scores.put(key, Math.max(0d, scores.get(key) - deduction));
        }
        double overall = 0.30 * scores.get("correctness") + 0.15 * scores.get("readability") + 0.10 * scores.get("naming")
                + 0.10 * scores.get("errorHandling") + 0.15 * scores.get("structure") + 0.10 * scores.get("performance")
                + 0.10 * scores.get("security");
        overall = SkillEvidenceService.round(overall);

        List<CodeReviewDtos.FindingDto> findings = new ArrayList<>();
        for (StaticCodeAnalyzer.Finding f : analysis.findings()) {
            findings.add(new CodeReviewDtos.FindingDto("STATIC_ANALYSIS", f.severity(), f.category(), f.line(), f.message(), f.suggestion()));
        }
        List<String> strengths = strengths(scores, analysis);
        List<String> recommendations = recommendations(findings, scores);
        String summary = "Deterministic static analysis of " + analysis.lineCount() + " lines (" + analysis.nonEmptyLines()
                + " non-empty). Overall " + overall + "/100. " + (findings.isEmpty() ? "No rule-based issues were detected."
                : findings.size() + " finding(s): " + findings.stream().limit(3).map(f -> f.category() + " (line " + f.line() + ")").reduce((a, b) -> a + ", " + b).orElse("") + ".");
        boolean aiGenerated = false;
        boolean demo = true;
        String notice = "Static analysis only: no live AI provider is configured. Scores are deterministic rule-based deductions.";

        if (allowAi && aiService.isLive()) {
            String system = "You are SkillBridge AI Code Reviewer. Review the submitted code for correctness, readability, naming, error handling, structure, "
                    + "performance/complexity and security. Return ONLY valid JSON: {\"summary\": string, \"strengths\": string[], \"recommendations\": string[], "
                    + "\"findings\": [{\"severity\": \"HIGH|MEDIUM|LOW|INFO\", \"category\": \"CORRECTNESS|READABILITY|NAMING|ERROR_HANDLING|STRUCTURE|PERFORMANCE|COMPLEXITY|SECURITY|BEST_PRACTICE\", "
                    + "\"line\": number, \"message\": string, \"suggestion\": string}]}. Be specific and do not invent line numbers.";
            String user = "Context: " + (request.context() == null ? "none" : request.context())
                    + "\nLanguage: " + language
                    + "\nRule-engine findings so far: " + findings.stream().limit(10).map(f -> "line " + f.line() + " " + f.category() + ": " + f.message()).reduce((a, b) -> a + " | " + b).orElse("none")
                    + "\nCode:\n```" + language + "\n" + request.code() + "\n```";
            AiResult result = aiService.complete(system, List.of(AiChatMessage.user(user)), 0.3, 1600, null);
            try {
                JsonNode root = JsonUtil.mapper().readTree(extractJson(result.content()));
                if (root.path("summary").isTextual() && !root.path("summary").asText().isBlank()) {
                    summary = root.path("summary").asText();
                }
                for (JsonNode n : root.path("findings")) {
                    String msg = n.path("message").asText("").trim();
                    if (msg.isEmpty()) {
                        continue;
                    }
                    findings.add(new CodeReviewDtos.FindingDto("AI", n.path("severity").asText("LOW").toUpperCase(Locale.ROOT),
                            n.path("category").asText("BEST_PRACTICE").toUpperCase(Locale.ROOT), n.path("line").asInt(0), msg,
                            n.path("suggestion").asText("")));
                }
                for (JsonNode n : root.path("strengths")) {
                    if (n.isTextual()) {
                        strengths.add(n.asText());
                    }
                }
                for (JsonNode n : root.path("recommendations")) {
                    if (n.isTextual()) {
                        recommendations.add(n.asText());
                    }
                }
                aiGenerated = true;
                demo = false;
                notice = "Review combines deterministic static analysis with live AI suggestions (findings are labelled by source).";
            } catch (Exception ignored) {
                // keep deterministic review
            }
        }

        CodeReview review = new CodeReview();
        review.setStudentProfile(profile);
        review.setTitle(request.title().trim());
        review.setLanguage(language);
        review.setSourceCode(request.code());
        review.setCorrectnessScore(round(scores.get("correctness")));
        review.setReadabilityScore(round(scores.get("readability")));
        review.setNamingScore(round(scores.get("naming")));
        review.setErrorHandlingScore(round(scores.get("errorHandling")));
        review.setStructureScore(round(scores.get("structure")));
        review.setPerformanceScore(round(scores.get("performance")));
        review.setSecurityScore(round(scores.get("security")));
        review.setOverallScore(overall);
        review.setSummary(summary);
        review.setFindings(JsonUtil.toJson(findings));
        review.setAutomatedTestStatus("NOT_RUN");
        review.setAutomatedTestDetails("No automated test suite was executed for this snippet. Automated correctness evidence comes from the Coding Lab (Judge0) and project tests; this review reports static and AI recommendations separately.");
        review.setAiGenerated(aiGenerated);
        review.setDemo(demo);
        review.setCreatedAt(Instant.now());
        review = codeReviewRepository.save(review);

        evidenceService.recordPracticalByName(profile, "Clean Code & Review", overall);
        activityTracker.touch(profile);

        return toResponse(review, dedupe(strengths), dedupe(recommendations), findings, notice);
    }

    @Transactional(readOnly = true)
    public List<CodeReviewDtos.CodeReviewSummary> history() {
        StudentProfile profile = currentUserService.student();
        return codeReviewRepository.findByStudentProfileIdOrderByCreatedAtDesc(profile.getId()).stream()
                .map(r -> new CodeReviewDtos.CodeReviewSummary(r.getId(), r.getTitle(), r.getLanguage(), r.getOverallScore(), r.isAiGenerated(), r.isDemo(), r.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public CodeReviewDtos.CodeReviewResponse get(Long id) {
        StudentProfile profile = currentUserService.student();
        CodeReview review = codeReviewRepository.findByIdAndStudentProfileId(id, profile.getId())
                .orElseThrow(() -> ApiException.notFound("Code review not found"));
        List<CodeReviewDtos.FindingDto> findings = parseFindings(review.getFindings());
        return toResponse(review, List.of(), List.of(), findings, null);
    }

    // ------------------------------------------------------------------ helpers

    private CodeReviewDtos.CodeReviewResponse toResponse(CodeReview r, List<String> strengths, List<String> recommendations,
                                                         List<CodeReviewDtos.FindingDto> findings, String notice) {
        return new CodeReviewDtos.CodeReviewResponse(r.getId(), r.getTitle(), r.getLanguage(), r.getSourceCode(),
                r.getCorrectnessScore(), r.getReadabilityScore(), r.getNamingScore(), r.getErrorHandlingScore(),
                r.getStructureScore(), r.getPerformanceScore(), r.getSecurityScore(), r.getOverallScore(), r.getSummary(),
                findings, strengths, recommendations, r.getAutomatedTestStatus(), r.getAutomatedTestDetails(),
                r.isAiGenerated(), r.isDemo(), notice, r.getCreatedAt());
    }

    public List<CodeReviewDtos.FindingDto> parseFindings(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return JsonUtil.mapper().readValue(json, new TypeReference<List<CodeReviewDtos.FindingDto>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<String> strengths(Map<String, Double> scores, StaticCodeAnalyzer.Analysis analysis) {
        List<String> out = new ArrayList<>();
        if (scores.get("correctness") >= 90 && analysis.bracketBalanced()) {
            out.add("Correctness: no structural correctness problems (balanced brackets, no String ==, no SQL concatenation) were detected.");
        }
        if (scores.get("security") >= 90) {
            out.add("Security: no hard-coded secrets, SQL injection patterns or swallowed exceptions were detected.");
        }
        if (scores.get("naming") >= 95) {
            out.add("Naming: variables use descriptive names.");
        }
        if (analysis.commentLines() > 0) {
            out.add("Readability: the code includes " + analysis.commentLines() + " comment line(s).");
        }
        if (analysis.usesCollection()) {
            out.add("Data structures: collection types are used, which keeps lookups and storage clear.");
        }
        if (out.isEmpty()) {
            out.add("The submission is complete enough to review; see findings for the highest-impact improvements.");
        }
        return out;
    }

    private List<String> recommendations(List<CodeReviewDtos.FindingDto> findings, Map<String, Double> scores) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        findings.stream().filter(f -> !f.severity().equals("INFO")).forEach(f -> out.add(f.suggestion()));
        if (scores.get("readability") < 80) {
            out.add("Add concise comments explaining *why* non-obvious logic exists and extract magic numbers into named constants.");
        }
        if (scores.get("structure") < 80) {
            out.add("Keep methods short and single-purpose; use early returns to flatten nested conditionals.");
        }
        Map.Entry<String, Double> lowest = scores.entrySet().stream().min(Map.Entry.comparingByValue()).orElse(null);
        if (lowest != null && lowest.getValue() < 100) {
            out.add("Lowest dimension: " + lowest.getKey() + " (" + lowest.getValue() + "/100). Focus your next refactor there and re-run the review.");
        }
        if (out.isEmpty()) {
            out.add("No rule-based improvements required. Run it through the Coding Lab with tests to verify runtime behaviour.");
        }
        return new ArrayList<>(out);
    }

    private String dimensionFor(String category) {
        return switch (category) {
            case "CORRECTNESS" -> "correctness";
            case "READABILITY" -> "readability";
            case "NAMING" -> "naming";
            case "ERROR_HANDLING" -> "errorHandling";
            case "STRUCTURE", "BEST_PRACTICE" -> "structure";
            case "PERFORMANCE", "COMPLEXITY" -> "performance";
            case "SECURITY" -> "security";
            default -> "structure";
        };
    }

    private String normalizeLanguage(String language) {
        String l = language == null ? "java" : language.trim().toLowerCase(Locale.ROOT);
        return switch (l) {
            case "js", "jsx" -> "javascript";
            case "py" -> "python";
            case "c++" -> "cpp";
            case "java", "python", "cpp", "javascript" -> l;
            default -> "java";
        };
    }

    private static List<String> dedupe(List<String> values) {
        return new ArrayList<>(new LinkedHashSet<>(values));
    }

    private static double round(double v) {
        return SkillEvidenceService.round(v);
    }

    private static String extractJson(String content) {
        int start = content.indexOf('{');
        int end = content.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalStateException("No JSON in AI response");
        }
        return content.substring(start, end + 1);
    }
}
