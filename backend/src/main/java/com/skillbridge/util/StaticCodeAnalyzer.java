package com.skillbridge.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic, rule-based static inspection of source code.
 * Used for (a) the demo fallback of the Code Review module, (b) the static-only
 * demo evaluation when Judge0 is not configured, and (c) the demo Mentor engine.
 * It NEVER executes code.
 */
public final class StaticCodeAnalyzer {

    public record Finding(int line, String severity, String category, String message, String suggestion) {}

    public record Analysis(int lineCount, int nonEmptyLines, int maxLoopDepth, boolean recursive, boolean usesCollection,
                           boolean bracketBalanced, int commentLines, List<Finding> findings) {
        public long count(String category) {
            return findings.stream().filter(f -> f.category().equals(category)).count();
        }
    }

    private static final Pattern LOOP = Pattern.compile("\\b(for|while|do)\\b|\\bforEach\\b|\\.each\\b");
    private static final Pattern STRING_CONCAT_IN_LOOP = Pattern.compile("\\+=\\s*[\\w\"']|\\w+\\s*=\\s*\\w+\\s*\\+\\s*[\\w\"]");
    private static final Pattern EMPTY_CATCH = Pattern.compile("catch\\s*\\([^)]*\\)\\s*\\{\\s*}");
    private static final Pattern PRINT_STACK = Pattern.compile("printStackTrace\\s*\\(");
    private static final Pattern SYSTEM_OUT = Pattern.compile("System\\.out\\.print|console\\.log\\(|\\bprint\\(");
    private static final Pattern SQL_KEYWORD = Pattern.compile("(?i)\\b(select|insert|update|delete)\\b.*\\b(from|into|set|where)\\b");
    private static final Pattern SECRET = Pattern.compile("(?i)(password|passwd|secret|api[_-]?key|token)\\s*=\\s*\"[^\"]{3,}\"");
    private static final Pattern SINGLE_VAR = Pattern.compile("\\b(int|long|double|float|String|var|let|const)\\s+([a-zA-Z])\\b");
    private static final Pattern MAGIC_NUMBER = Pattern.compile("(?<![\\w.])(\\d{2,})(?![\\w.])");
    private static final Pattern SELF_CALL = Pattern.compile("(\\w+)\\s*\\([^;{)]*\\)\\s*\\{");
    private static final Pattern STRING_EQ = Pattern.compile("(\\w+)\\s*==\\s*\"|\"\\s*==\\s*\\w+");
    private static final Pattern PRINTF = Pattern.compile("printf\\s*\\(");

    private StaticCodeAnalyzer() {
    }

    public static Analysis analyze(String language, String code) {
        String lang = language == null ? "java" : language.toLowerCase();
        List<Finding> findings = new ArrayList<>();
        if (code == null || code.isBlank()) {
            findings.add(new Finding(1, "HIGH", "CORRECTNESS", "The source code is empty.", "Provide an implementation before running or reviewing."));
            return new Analysis(0, 0, 0, false, false, false, 0, findings);
        }
        String[] lines = code.split("\\R", -1);
        int nonEmpty = 0;
        int commentLines = 0;
        int maxLoopDepth = 0;
        boolean recursive = false;
        boolean usesCollection = Pattern.compile("List<|Map<|Set<|ArrayList|HashMap|HashSet|dict\\(|\\[\\]").matcher(code).find();
        int commentDepth = 0;
        boolean inBlockComment = false;

        // Strip string/char literals for brace counting to avoid false positives.
        String withoutLiterals = code.replaceAll("\"(\\\\.|[^\"\\\\])*\"", "\"\"").replaceAll("'(\\\\.|[^'\\\\])*'", "''");
        boolean balanced = isBalanced(withoutLiterals);

        for (int i = 0; i < lines.length; i++) {
            String raw = lines[i];
            String line = raw.trim();
            int lineNo = i + 1;
            if (line.isEmpty()) {
                continue;
            }
            nonEmpty++;
            if (line.startsWith("//") || line.startsWith("#") || line.startsWith("/*") || line.startsWith("*")) {
                commentLines++;
                if (line.startsWith("/*")) {
                    inBlockComment = true;
                }
            }
            if (inBlockComment && line.contains("*/")) {
                inBlockComment = false;
            }
            String scan = stripComment(line);

            // loop depth estimation
            if (LOOP.matcher(scan).find()) {
                commentDepth++;
                maxLoopDepth = Math.max(maxLoopDepth, commentDepth);
                if (STRING_CONCAT_IN_LOOP.matcher(scan).find() && ("java".equals(lang) || "javascript".equals(lang))) {
                    findings.add(new Finding(lineNo, "MEDIUM", "PERFORMANCE",
                            "String concatenation inside a loop creates many intermediate String objects.",
                            "Use StringBuilder (Java) or an array + join (JavaScript) inside loops."));
                }
                if (SQL_KEYWORD.matcher(scan).find()) {
                    findings.add(new Finding(lineNo, "HIGH", "PERFORMANCE",
                            "A database query appears to run inside a loop (N+1 query pattern).",
                            "Fetch the needed rows in a single query with a JOIN or an IN clause."));
                }
            }
            if (scan.startsWith("}") || scan.equals("}")) {
                commentDepth = Math.max(0, commentDepth - 1);
            }

            // self-recursion detection
            Matcher m = SELF_CALL.matcher(scan);
            if (m.find()) {
                String name = m.group(1);
                if (!isKeyword(name)) {
                    Pattern call = Pattern.compile("\\b" + Pattern.quote(name) + "\\s*\\(");
                    long occurrences = call.matcher(code).results().count();
                    if (occurrences > 1) {
                        recursive = true;
                    }
                }
            }

            if (SQL_KEYWORD.matcher(scan).find() && Pattern.compile("\\+\\s*\\w+|String\\.format|\\$\\{|f\"|\\+\\s*\"").matcher(scan).find()) {
                findings.add(new Finding(lineNo, "HIGH", "SECURITY",
                        "SQL query is built by concatenating/interpolating values — SQL injection risk.",
                        "Use PreparedStatement placeholders (?) or Spring Data JPA derived/parameterized queries."));
            }
            if (SECRET.matcher(scan).find()) {
                findings.add(new Finding(lineNo, "HIGH", "SECURITY",
                        "Hard-coded credential or secret detected.",
                        "Read secrets from environment variables or a secret manager; never commit them."));
            }
            if (PRINT_STACK.matcher(scan).find()) {
                findings.add(new Finding(lineNo, "MEDIUM", "ERROR_HANDLING",
                        "printStackTrace() leaks internals and is not structured logging.",
                        "Use a logger (SLF4J) and handle the exception meaningfully."));
            }
            if (EMPTY_CATCH.matcher(scan).find() || (scan.startsWith("catch") && scan.endsWith("{}"))) {
                findings.add(new Finding(lineNo, "HIGH", "ERROR_HANDLING",
                        "Empty catch block silently swallows exceptions.",
                        "Log the error and either recover or rethrow a meaningful exception."));
            }
            if ("python".equals(lang) && Pattern.compile("except\\s*:").matcher(scan).find()) {
                findings.add(new Finding(lineNo, "MEDIUM", "ERROR_HANDLING",
                        "Bare except clause catches everything, including KeyboardInterrupt.",
                        "Catch a specific exception type, e.g. `except ValueError:`."));
            }
            if (STRING_EQ.matcher(scan).find() && "java".equals(lang)) {
                findings.add(new Finding(lineNo, "HIGH", "CORRECTNESS",
                        "Strings are compared with == which compares references, not content.",
                        "Use value.equals(other) or Objects.equals(value, other)."));
            }
            if (MAGIC_NUMBER.matcher(scan).find() && !SQL_KEYWORD.matcher(scan).find() && !scan.contains("100")) {
                findings.add(new Finding(lineNo, "LOW", "READABILITY",
                        "Magic number found in logic.",
                        "Extract it into a named constant that explains its meaning."));
            }
            Matcher sv = SINGLE_VAR.matcher(scan);
            if (sv.find() && !List.of("i", "j", "k", "n", "m", "x", "y").contains(sv.group(2))) {
                findings.add(new Finding(lineNo, "LOW", "NAMING",
                        "Non-descriptive single-letter variable '" + sv.group(2) + "'.",
                        "Rename it to a noun that describes what it holds."));
            }
        }

        if (!balanced) {
            findings.add(new Finding(lines.length, "HIGH", "CORRECTNESS",
                    "Braces/parentheses/brackets are unbalanced — the code will not compile or parse.",
                    "Check that every { } ( ) [ ] pair is closed in the right order."));
        }
        if (SYSTEM_OUT.matcher(code).find()) {
            long count = SYSTEM_OUT.matcher(code).results().count();
            if (count >= 3) {
                findings.add(new Finding(1, "LOW", "BEST_PRACTICE",
                        "Frequent console/debug printing (" + count + " occurrences) clutters output and logic.",
                        "Use a proper logger for diagnostics and keep console output for user-facing results only."));
            }
        }
        if (nonEmpty > 0 && commentLines == 0 && nonEmpty > 25) {
            findings.add(new Finding(1, "LOW", "READABILITY",
                    "No comments or documentation in a non-trivial implementation.",
                    "Add a short Javadoc/docstring describing purpose, inputs and outputs of key methods."));
        }
        if (!recursive && maxLoopDepth >= 2) {
            findings.add(new Finding(1, "INFO", "COMPLEXITY",
                    "Nested loops detected (depth " + maxLoopDepth + ") — likely O(n^" + maxLoopDepth + ") time.",
                    "Consider a hash map for O(n) lookups or sorting + two pointers."));
        }
        if (recursive) {
            findings.add(new Finding(1, "INFO", "COMPLEXITY",
                    "Recursive method detected.",
                    "State the recurrence (e.g. T(n) = 2T(n/2) + O(n)) and watch for missing base cases."));
        }

        return new Analysis(lines.length, nonEmpty, maxLoopDepth, recursive, usesCollection, balanced, commentLines, findings);
    }

    private static boolean isKeyword(String name) {
        return List.of("if", "for", "while", "switch", "catch", "synchronized", "function", "def", "else", "try").contains(name);
    }

    private static String stripComment(String line) {
        int idx = line.indexOf("//");
        if (idx >= 0) {
            return line.substring(0, idx);
        }
        return line;
    }

    private static boolean isBalanced(String s) {
        java.util.Deque<Character> stack = new java.util.ArrayDeque<>();
        for (char c : s.toCharArray()) {
            if (c == '{' || c == '(' || c == '[') {
                stack.push(c);
            } else if (c == '}' || c == ')' || c == ']') {
                if (stack.isEmpty()) {
                    return false;
                }
                char open = stack.pop();
                if ((c == '}' && open != '{') || (c == ')' && open != '(') || (c == ']' && open != '[')) {
                    return false;
                }
            }
        }
        return stack.isEmpty();
    }
}
