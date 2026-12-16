package com.skillbridge.service.impl;

import com.skillbridge.entity.CodingChallenge;
import com.skillbridge.entity.CodingTestCase;
import com.skillbridge.entity.enums.SubmissionStatus;
import com.skillbridge.exception.ApiException;
import com.skillbridge.integration.codeexecution.Judge0Client;
import com.skillbridge.integration.codeexecution.Judge0ExecutionResult;
import com.skillbridge.integration.codeexecution.Judge0Language;
import com.skillbridge.util.StaticCodeAnalyzer;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Code execution orchestration. All real execution is delegated to Judge0 (remote sandbox).
 * When Judge0 is not configured, SkillBridge NEVER executes submitted code on the application server:
 * it performs static inspection only and clearly labels the result as NOT EXECUTED.
 */
@Service
public class CodeExecutionService {

    public static final String DEMO_EXECUTION_NOTICE = "DEMO MODE — Judge0 is not configured, so your code was NOT executed. "
            + "Only static text inspection was performed and this attempt is not counted as practical evidence. "
            + "Set JUDGE0_BASE_URL (and JUDGE0_API_KEY if required) to enable real sandboxed execution.";

    public record ExecutionOutcome(
            String status,
            String statusLabel,
            String stdout,
            String stderr,
            String compileOutput,
            Long timeMs,
            Long memoryKb,
            boolean demo,
            String message) {
    }

    public record TestOutcome(
            int orderIndex,
            boolean hidden,
            boolean passed,
            String input,
            String expectedOutput,
            String actualOutput,
            String statusLabel,
            Long timeMs,
            String stderr,
            String compileOutput) {
    }

    public record EvaluationOutcome(
            SubmissionStatus status,
            int passedTests,
            int totalTests,
            Long timeMs,
            Long memoryKb,
            String stdout,
            String stderr,
            String compilerOutput,
            String failureMessage,
            boolean demo,
            String message,
            List<TestOutcome> tests) {
    }

    private final Judge0Client judge0Client;

    public CodeExecutionService(Judge0Client judge0Client) {
        this.judge0Client = judge0Client;
    }

    public boolean isConfigured() {
        return judge0Client.isConfigured();
    }

    public Judge0Language requireLanguage(String key) {
        return Judge0Language.fromKey(key)
                .orElseThrow(() -> ApiException.badRequest("Unsupported language. Choose java, python, cpp or javascript."));
    }

    /** "Run" with custom input — no test comparison, just output. */
    public ExecutionOutcome runCustom(String languageKey, String code, String customInput) {
        Judge0Language language = requireLanguage(languageKey);
        if (!judge0Client.isConfigured()) {
            return staticOnlyOutcome(languageKey, code);
        }
        try {
            Judge0ExecutionResult result = judge0Client.execute(language, code, customInput == null ? "" : customInput, null);
            return new ExecutionOutcome(statusFor(result), result.statusDescription(), result.stdout(), result.stderr(),
                    result.compileOutput(), result.timeMs(), result.memoryKb(), false, null);
        } catch (Exception e) {
            throw ApiException.badGateway("Code execution service is unavailable: " + e.getMessage());
        }
    }

    /** "Submit" — runs every test case (including hidden ones) through Judge0. */
    public EvaluationOutcome evaluate(CodingChallenge challenge, String languageKey, String code) {
        Judge0Language language = requireLanguage(languageKey);
        List<CodingTestCase> testCases = challenge.getTestCases();
        int total = testCases.size();
        if (!judge0Client.isConfigured()) {
            StaticCodeAnalyzer.Analysis analysis = StaticCodeAnalyzer.analyze(languageKey, code);
            String issues = analysis.findings().isEmpty() ? "no obvious structural issues"
                    : analysis.findings().stream().limit(3).map(f -> "line " + f.line() + ": " + f.message()).reduce((a, b) -> a + " | " + b).orElse("");
            return new EvaluationOutcome(SubmissionStatus.DEMO_NOT_EXECUTED, 0, total, null, null, null, null, null,
                    "Static inspection only: " + issues + ".", true, DEMO_EXECUTION_NOTICE, List.of());
        }
        List<TestOutcome> outcomes = new ArrayList<>();
        boolean compileError = false;
        boolean timeLimit = false;
        boolean runtimeError = false;
        int passed = 0;
        Long maxTime = null;
        Long maxMemory = null;
        String firstStdout = null, firstStderr = null, firstCompile = null;
        for (CodingTestCase tc : testCases) {
            try {
                Judge0ExecutionResult r = judge0Client.execute(language, code, tc.getInput() == null ? "" : tc.getInput(), null);
                if (r.timeMs() != null) {
                    maxTime = maxTime == null ? r.timeMs() : Math.max(maxTime, r.timeMs());
                }
                if (r.memoryKb() != null) {
                    maxMemory = maxMemory == null ? r.memoryKb() : Math.max(maxMemory, r.memoryKb());
                }
                if (r.statusId() == 6) {
                    compileError = true;
                    firstCompile = r.compileOutput();
                    outcomes.add(new TestOutcome(tc.getOrderIndex(), tc.isHidden(), false, tc.getInput(), tc.getExpectedOutput(),
                            null, r.statusDescription(), r.timeMs(), r.stderr(), r.compileOutput()));
                    break;
                }
                if (r.statusId() == 5) {
                    timeLimit = true;
                } else if (r.statusId() > 6) {
                    runtimeError = true;
                }
                boolean ok = r.accepted() && normalize(r.stdout()).equals(normalize(tc.getExpectedOutput()));
                if (ok) {
                    passed++;
                }
                if (firstStdout == null && r.stdout() != null) {
                    firstStdout = r.stdout();
                }
                if (firstStderr == null && r.stderr() != null && !r.stderr().isBlank()) {
                    firstStderr = r.stderr();
                }
                outcomes.add(new TestOutcome(tc.getOrderIndex(), tc.isHidden(), ok, tc.getInput(), tc.getExpectedOutput(),
                        r.stdout(), r.statusDescription(), r.timeMs(), r.stderr(), r.compileOutput()));
            } catch (Exception e) {
                throw ApiException.badGateway("Code execution service is unavailable: " + e.getMessage());
            }
        }
        SubmissionStatus status;
        String message;
        if (compileError) {
            status = SubmissionStatus.COMPILATION_ERROR;
            message = "Compilation failed. Fix the compiler output and submit again.";
        } else if (passed == total && total > 0) {
            status = SubmissionStatus.ACCEPTED;
            message = "All " + total + " test case(s) passed.";
        } else if (timeLimit) {
            status = SubmissionStatus.TIME_LIMIT_EXCEEDED;
            message = passed + "/" + total + " test cases passed before exceeding the time limit.";
        } else if (runtimeError) {
            status = SubmissionStatus.RUNTIME_ERROR;
            message = passed + "/" + total + " test cases passed; a runtime error occurred.";
        } else {
            status = SubmissionStatus.WRONG_ANSWER;
            message = passed + "/" + total + " test cases passed.";
        }
        return new EvaluationOutcome(status, passed, total, maxTime, maxMemory, firstStdout, firstStderr, firstCompile,
                compileError ? null : message, false, message, outcomes);
    }

    private ExecutionOutcome staticOnlyOutcome(String languageKey, String code) {
        StaticCodeAnalyzer.Analysis analysis = StaticCodeAnalyzer.analyze(languageKey, code);
        StringBuilder detail = new StringBuilder(DEMO_EXECUTION_NOTICE).append(" Static inspection summary: ")
                .append(analysis.lineCount()).append(" lines, brackets balanced: ").append(analysis.bracketBalanced()).append(". ");
        if (analysis.findings().isEmpty()) {
            detail.append("No obvious structural issues were detected (this does NOT mean the code is correct).");
        } else {
            detail.append(analysis.findings().size()).append(" potential issue(s): ");
            analysis.findings().stream().limit(4).forEach(f -> detail.append("[line ").append(f.line()).append("] ")
                    .append(f.message()).append(" "));
        }
        return new ExecutionOutcome(SubmissionStatus.DEMO_NOT_EXECUTED.name(), "Not executed (demo mode)", null, null, null,
                null, null, true, detail.toString());
    }

    private String statusFor(Judge0ExecutionResult result) {
        return switch (result.statusId()) {
            case 3 -> SubmissionStatus.ACCEPTED.name();
            case 4 -> SubmissionStatus.WRONG_ANSWER.name();
            case 5 -> SubmissionStatus.TIME_LIMIT_EXCEEDED.name();
            case 6 -> SubmissionStatus.COMPILATION_ERROR.name();
            case 7, 8, 9, 10, 11, 12 -> SubmissionStatus.RUNTIME_ERROR.name();
            default -> SubmissionStatus.QUEUED.name();
        };
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\r\n", "\n").stripTrailing();
    }
}
