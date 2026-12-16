package com.skillbridge.service.impl;

import com.skillbridge.dto.SkillDtos;
import com.skillbridge.entity.enums.MentorMode;
import com.skillbridge.util.StaticCodeAnalyzer;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic demo engine used ONLY when no live LLM is configured (or it is unreachable).
 * Every response is explicitly labelled as DEMO MODE. It analyses the student's code statically
 * and adapts to the student's weakest skills, but it is not a language model.
 */
@Component
public class DemoMentorEngine {

    public static final String DEMO_PREFIX = "> **DEMO MODE** — No live AI provider is configured, so this reply was generated locally by SkillBridge's deterministic demo engine (static analysis + rule-based guidance), not by an LLM.\n\n";

    private static final Map<String, String> CONCEPTS = new LinkedHashMap<>();

    static {
        CONCEPTS.put("inheritance", "**Inheritance** lets a class reuse and specialise another class (`class Dog extends Animal`). The child gets the parent's accessible members and can add or override behaviour.\n\n- Use it for a genuine *is-a* relationship.\n- Prefer **composition** (`has-a`) when you only want to reuse behaviour.\n- Mark methods you intend to override thoughtfully; `final` prevents overriding.\n- In Java a class extends only one class, but can implement many interfaces.\n- Always call `super(...)` when the parent has no no-arg constructor.");
        CONCEPTS.put("polymorphism", "**Polymorphism** means one reference type, many runtime behaviours. With `Animal a = new Dog(); a.speak();` Java decides at runtime which `speak()` runs.\n\n- Achieved through **overriding** (runtime) and **overloading** (compile time).\n- Program to an interface: `List<String> names = new ArrayList<>();`\n- It is what makes code extensible without modifying existing classes.");
        CONCEPTS.put("interface", "An **interface** defines a contract (what a class must do) without state. Since Java 8 it can contain `default` and `static` methods. Implement it with `implements`.\n\n- Use interfaces to decouple layers (e.g. `PaymentService` interface + `StripePaymentService` implementation).\n- An abstract class is better when subclasses share state or partial implementation.");
        CONCEPTS.put("hashmap", "**HashMap** stores key → value pairs with average **O(1)** `get`/`put`. It handles collisions with a linked list that turns into a red-black tree when a bucket grows large.\n\n- Keys must implement `equals` and `hashCode` consistently.\n- `getOrDefault(key, 0)` is handy for frequency counting.\n- `containsKey` before `get` avoids treating a stored `null` as absent.\n- Iteration order is not guaranteed — use `LinkedHashMap` if order matters.");
        CONCEPTS.put("two pointer", "**Two pointers** uses two indices moving through the data to avoid nested loops.\n\n1. Opposite ends: `left = 0`, `right = n - 1`; move the pointer that fixes the current violation (palindrome check, sorted two-sum, container with most water).\n2. Same direction (fast/slow): remove duplicates in place, detect cycles.\n\nWhy it works: each pointer only moves forward, so total work is **O(n)** with **O(1)** extra space.");
        CONCEPTS.put("sliding window", "**Sliding window** maintains a contiguous range `[left, right]` and expands/shrinks it in O(n).\n\n- Use it for *longest/shortest subarray or substring* problems with a constraint.\n- Expand with `right`; while the window is invalid, move `left` and update the state (counts, sum).\n- Keep a `HashMap<Character, Integer>` for character counts.\n- Every element enters and leaves the window at most once → **O(n)**.");
        CONCEPTS.put("dynamic programming", "**Dynamic programming** solves problems with *overlapping subproblems* and *optimal substructure*.\n\n1. Define the state: `dp[i]` = answer for the first `i` items.\n2. Write the transition: e.g. `dp[i] = dp[i-1] + dp[i-2]`.\n3. Set base cases.\n4. Choose order and optimise space if only the last few states are needed.\n\nStart with a brute-force recursive solution, add memoization, then convert to tabulation.");
        CONCEPTS.put("recursion", "**Recursion** is a function calling itself on a smaller input.\n\n- Every recursive function needs a **base case** that stops the recursion.\n- The recursive step must move toward the base case (smaller index, smaller number…).\n- Draw the call tree to find repeated work → memoization.\n- Recursion depth is limited by the stack; deep inputs may overflow it.");
        CONCEPTS.put("sql join", "**SQL joins** combine rows from two tables using a related column.\n\n- `INNER JOIN` keeps only matching rows.\n- `LEFT JOIN` keeps all left rows, filling `NULL` on the right — use it for \"including zero\" requirements.\n- `RIGHT JOIN` is the mirror; `CROSS JOIN` is the cartesian product.\n- After joining, `GROUP BY` collapses rows and `COUNT(e.id)` (not `COUNT(*)`) correctly counts zero children.\n- Filter on the right table inside `ON` for LEFT JOIN, not in `WHERE` (which turns it into an inner join).");
        CONCEPTS.put("spring boot", "**Spring Boot** is an opinionated Spring setup: `@SpringBootApplication` enables component scanning and auto-configuration.\n\n- `@RestController` + `@RequestMapping` expose HTTP endpoints.\n- `@Service` holds business logic; `@Repository` (Spring Data JPA interfaces) handles persistence.\n- Constructor injection is the recommended way to wire dependencies.\n- `@Transactional` makes a service method atomic.\n- Configuration and secrets belong in `application.properties` / environment variables.");
        CONCEPTS.put("rest api", "**REST API** design checklist:\n\n- Nouns in paths (`/api/students/42/applications`), verbs are HTTP methods.\n- `GET` read, `POST` create (201 + Location), `PUT` replace, `PATCH` partial, `DELETE` remove (204).\n- Status codes: 400 validation, 401 unauthenticated, 403 forbidden, 404 missing, 409 conflict, 500 server error.\n- Never expose entities — use request/response DTOs with validation.\n- Paginate list endpoints (`?page=0&size=20`).");
        CONCEPTS.put("react", "**React fundamentals:**\n\n- Components are functions returning JSX; props flow down, events flow up.\n- `useState` holds local state; never mutate it — call the setter with a new value.\n- `useEffect(() => { ... return cleanup; }, [deps])` runs side effects (e.g. data fetching).\n- Render lists with stable `key` props.\n- Never hard-code data — fetch it from the backend in a service module.");
        CONCEPTS.put("git", "**Git workflow:**\n\n1. `git switch -c feature/login` (or `git checkout -b feature/login`).\n2. Commit small logical changes: `git add .` then `git commit -m \"Add login form\"`.\n3. `git push -u origin feature/login`.\n4. Open a pull request; describe what, why and how it was tested.\n5. Bring in the latest main with `git pull origin main` (merge) or `git rebase origin/main` before merging.");
        CONCEPTS.put("complexity", "**Big-O** describes how running time grows with input size n.\n\n- O(1) constant, O(log n) binary search, O(n) single pass, O(n log n) sorting, O(n²) nested loops, O(2ⁿ) naive recursion.\n- Count the loops and how many times each element is processed; nested loops over the same n multiply.\n- Space complexity counts extra memory you allocate (a HashMap of n entries is O(n)).");
        CONCEPTS.put("exception", "**Java exceptions:** checked exceptions must be declared or caught; unchecked (`RuntimeException`) need not be.\n\n- Catch specific exceptions, not `Exception` everywhere.\n- Never leave a catch block empty — log and recover or rethrow.\n- Use try-with-resources for files/streams.\n- Create custom exceptions for domain errors and map them to HTTP statuses in `@RestControllerAdvice`.");
        CONCEPTS.put("jpa", "**Spring Data JPA:** declare an interface extending `JpaRepository<Entity, Long>` and Spring generates the implementation.\n\n- Derived queries: `findByEmailIgnoreCase(String email)`.\n- Use `@ManyToOne(fetch = LAZY)` for associations and `JOIN FETCH` when you need them loaded.\n- Avoid returning entities from controllers: map to DTOs inside `@Transactional` services.\n- `ddl-auto=update` is fine for development; use migrations for production.");
    }

    private static final Map<String, String> PROBLEM_PATTERNS = new LinkedHashMap<>();

    static {
        PROBLEM_PATTERNS.put("palindrome", "Use two pointers from both ends, skipping non-alphanumeric characters, and compare characters until the pointers meet.");
        PROBLEM_PATTERNS.put("two sum", "Scan once; for each number check whether `target - current` already exists in a HashMap, otherwise store the current number with its index.");
        PROBLEM_PATTERNS.put("substring", "Think about a sliding window with a map of character counts; shrink from the left while a duplicate exists.");
        PROBLEM_PATTERNS.put("subarray", "If it asks for a contiguous subarray or longest/shortest window, try sliding window or prefix sums.");
        PROBLEM_PATTERNS.put("anagram", "Count character frequencies with an array of 26 or a HashMap and compare the counts.");
        PROBLEM_PATTERNS.put("duplicate", "A HashSet lets you detect a duplicate while scanning once: if `add()` returns false, you found it.");
        PROBLEM_PATTERNS.put("binary search", "Maintain `low` and `high`, compute `mid = low + (high - low) / 2`, and narrow the range based on the comparison.");
        PROBLEM_PATTERNS.put("join", "Identify the join key, decide INNER vs LEFT based on whether unmatched rows must be kept, then GROUP BY the entity you want one row per.");
        PROBLEM_PATTERNS.put("climbing stairs", "The last step comes from n-1 or n-2, so `dp[i] = dp[i-1] + dp[i-2]` with base cases dp[0]=1, dp[1]=1.");
        PROBLEM_PATTERNS.put("reverse", "Swap symmetric elements with two pointers, or use `StringBuilder.reverse()` for strings.");
    }

    public String respond(MentorMode mode, String message, String code, String language, List<SkillDtos.SkillScoreDto> skills) {
        String effectiveCode = code != null && !code.isBlank() ? code : extractCodeFromMessage(message);
        String lang = language == null || language.isBlank() ? guessLanguage(effectiveCode) : language;
        String body = switch (mode) {
            case EXPLAIN -> explain(message, effectiveCode, lang, skills);
            case DEBUG -> debug(message, effectiveCode, lang);
            case HINTS -> hints(message, effectiveCode, skills);
            case IMPROVE -> improve(effectiveCode, lang);
            case CHAT -> chat(message, effectiveCode, skills);
        };
        return DEMO_PREFIX + body;
    }

    // ------------------------------------------------------------------ modes

    private String explain(String message, String code, String language, List<SkillDtos.SkillScoreDto> skills) {
        if (code == null || code.isBlank()) {
            String concept = findConcept(message);
            if (concept != null) {
                return "### Explanation: " + concept + "\n\n" + CONCEPTS.get(concept) + "\n\n" + adaptiveNote(skills);
            }
            return "### Let's explain your code\n\nPaste the code you want explained (in the code box or inside your message) and I will walk through it **line by line**.\n\nIn the meantime, tell me which part confuses you — for example: \"why is there a loop inside a loop?\" or \"what does `super` do?\".\n\n" + adaptiveNote(skills);
        }
        StaticCodeAnalyzer.Analysis analysis = StaticCodeAnalyzer.analyze(language, code);
        StringBuilder sb = new StringBuilder("### Line-by-line explanation\n\n");
        String[] lines = code.split("\\R", -1);
        int shown = 0;
        for (int i = 0; i < lines.length && shown < 45; i++) {
            String line = lines[i].trim();
            if (line.isEmpty() || line.startsWith("//") || line.startsWith("/*") || line.startsWith("*")) {
                continue;
            }
            sb.append("- **Line ").append(i + 1).append(":** `").append(truncate(line, 90)).append("` — ")
                    .append(describeLine(line, language)).append("\n");
            shown++;
        }
        if (lines.length > 45) {
            sb.append("\n*(Explanation limited to the first 45 non-empty lines.)*\n");
        }
        sb.append("\n### What this code does overall\n\n");
        sb.append("The snippet has ").append(analysis.nonEmptyLines()).append(" non-empty lines");
        if (analysis.maxLoopDepth() > 0) {
            sb.append(", reaches loop nesting depth ").append(analysis.maxLoopDepth())
                    .append(" (roughly O(n^").append(analysis.maxLoopDepth()).append(") if each loop runs over n items)");
        }
        if (analysis.recursive()) {
            sb.append(" and contains a recursive call");
        }
        sb.append(". ").append(analysis.usesCollection() ? "It uses collection types, which is good for readability and performance." : "It does not use any collection types yet — a HashMap/HashSet can often remove a nested loop.");
        if (!analysis.bracketBalanced()) {
            sb.append("\n\n⚠️ **Heads-up:** the braces/parentheses look unbalanced, so the code probably will not compile.");
        }
        sb.append("\n\n").append(adaptiveNote(skills));
        return sb.toString();
    }

    private String debug(String message, String code, String language) {
        if (code == null || code.isBlank()) {
            String concept = findConcept(message);
            StringBuilder sb = new StringBuilder("### Find the bug — I need the code\n\n");
            sb.append("Paste the failing code in the code box and I will inspect it statically. A good bug report includes: **expected behaviour, actual behaviour, and the exact error message or stack trace**.\n\n");
            sb.append("While you gather that, here is a debugging checklist:\n\n");
            sb.append("1. Read the stack trace from the **top-most line in your own code**.\n2. Reproduce the bug with the smallest possible input.\n3. Print or inspect values just before the failing line.\n4. Check boundaries: `<` vs `<=`, index `0` and `n-1`, empty input.\n5. Check nullability and types.\n6. Change one thing at a time and re-run.\n");
            if (concept != null) {
                sb.append("\nYou asked about **").append(concept).append("**:\n\n").append(CONCEPTS.get(concept)).append("\n");
            }
            return sb.toString();
        }
        StaticCodeAnalyzer.Analysis analysis = StaticCodeAnalyzer.analyze(language, code);
        StringBuilder sb = new StringBuilder("### Static bug inspection\n\n");
        sb.append("I inspected your code **without executing it**. Here is what a careful reader (or compiler) would flag:\n\n");
        if (analysis.findings().isEmpty()) {
            sb.append("- ✅ No structural problems found by the static checks (unbalanced brackets, empty catch, `==` on Strings, SQL concatenation, off-by-one indicators were all clean).\n");
        } else {
            for (StaticCodeAnalyzer.Finding f : analysis.findings()) {
                sb.append("- **Line ").append(f.line()).append(" · ").append(f.category()).append(" · ").append(f.severity()).append(":** ")
                        .append(f.message()).append(" → *").append(f.suggestion()).append("*\n");
            }
        }
        sb.append("\n### Hypothesis-driven checklist for the remaining logic\n\n");
        sb.append("1. **Inputs & outputs:** trace the code by hand with the smallest failing input.\n2. **Boundaries:** `for (int i = 0; i < n; i++)` vs `i <= n`; is index `n-1` processed?\n3. **Accumulators:** is the result variable initialised correctly (0, 1, `Integer.MIN_VALUE`)?\n4. **Nullability:** could a returned value be `null` before dereferencing?\n5. **Recursion:** is there a base case, and does every call move toward it?\n6. **Types:** integer division (`5 / 2 == 2`), integer overflow, comparing Strings with `==`.\n");
        if (!analysis.bracketBalanced()) {
            sb.append("\n⚠️ **Likely compile error:** brackets are unbalanced.\n");
        }
        sb.append("\n").append("If you share the error message (stack trace), I can point you to the exact line to inspect.");
        return sb.toString();
    }

    private String hints(String message, String code, List<SkillDtos.SkillScoreDto> skills) {
        String lower = (message == null ? "" : message).toLowerCase(Locale.ROOT);
        String pattern = PROBLEM_PATTERNS.entrySet().stream().filter(e -> lower.contains(e.getKey())).map(Map.Entry::getValue).findFirst().orElse(null);
        StringBuilder sb = new StringBuilder("### Progressive hints\n\n");
        sb.append("I will not hand you the full solution — try each hint and attempt the next step yourself.\n\n");
        sb.append("**Hint 1 — Understand the problem.**\n").append(hint1(message, lower)).append("\n\n");
        sb.append("**Hint 2 — Start simple.**\n").append(hint2(lower, code)).append("\n\n");
        sb.append("**Hint 3 — Choose the right tool.**\n").append(pattern != null ? pattern : hint3(lower, code)).append("\n\n");
        sb.append("**Hint 4 — Structure before syntax.**\n").append(hint4(lower)).append("\n\n");
        sb.append("**Now try it yourself.** Write your attempt (even if incomplete), run it in the Coding Lab, and tell me what happens. If you're still stuck, ask for the *next* hint and explain what you have tried so far.\n\n");
        sb.append(adaptiveNote(skills));
        return sb.toString();
    }

    private String hint1(String message, String lower) {
        if (lower.contains("sql") || lower.contains("join")) {
            return "List the columns you must output, which table each comes from, and whether rows without a match must still appear. Say it in one English sentence first.";
        }
        if (lower.contains("spring") || lower.contains("api")) {
            return "Identify the resource, the HTTP verb, the request body, and the status codes for success and for each error case.";
        }
        StringBuilder sb = new StringBuilder("Restate the problem in your own words: given `input`, return `output`. " +
                "Write down one small example and the expected result.");
        if (message != null && !message.isBlank()) {
            sb.append(" You said: *\"").append(truncate(message.trim(), 160)).append("\"* — what are the inputs, the outputs, and the constraints?");
        }
        return sb.toString();
    }

    private String hint2(String lower, String code) {
        if (code != null && !code.isBlank()) {
            return "Your current attempt is in the editor. Add one or two print statements (or breakpoints) at the start and end of each loop to see how the variables change on the smallest example. Does the output match your hand trace?";
        }
        return "Write the brute-force solution first: how would you check every possible answer with nested loops? What is its time complexity? Getting a correct slow version gives you a reference to test faster ideas against.";
    }

    private String hint3(String lower, String code) {
        if (lower.contains("array") || lower.contains("sum")) {
            return "Consider whether a **HashMap** can trade memory for speed: what would you store as the key, and what as the value, so the inner loop disappears?";
        }
        if (lower.contains("string")) {
            return "Consider a frequency array/map of characters, or two pointers moving from both ends.";
        }
        if (code != null && !code.isBlank()) {
            StaticCodeAnalyzer.Analysis analysis = StaticCodeAnalyzer.analyze("java", code);
            if (analysis.maxLoopDepth() >= 2) {
                return "You have nested loops (depth " + analysis.maxLoopDepth() + "). Ask: can a HashSet/HashMap/prefix sum remember previous results so you only scan once?";
            }
        }
        return "Which data structure makes the key operation O(1)? HashMap for lookups, HashSet for membership, Stack for nesting, Queue for order, two pointers for sorted data.";
    }

    private String hint4(String lower) {
        if (lower.contains("sql") || lower.contains("join")) {
            return "Skeleton: `SELECT ... FROM main_table m LEFT JOIN child_table c ON c.m_id = m.id GROUP BY m.id, m.name ORDER BY COUNT(c.id) DESC;` — fill in the columns and explain why LEFT (not INNER) is required.";
        }
        return "Pseudocode skeleton:\n```\nfunction solve(input):\n    initialise state (map/pointers/result)\n    for each element:\n        update state\n        check the condition and update result\n    return result\n```\nFill in the three blank parts in words before writing Java.";
    }

    private String improve(String code, String language) {
        if (code == null || code.isBlank()) {
            return "### Improve my code\n\nPaste your code and I will suggest improvements to structure, naming, readability, performance and error handling. Run the **Code Review** module too — it produces a scored report with line-level findings.\n\n" + adaptiveNote(null);
        }
        StaticCodeAnalyzer.Analysis analysis = StaticCodeAnalyzer.analyze(language, code);
        StringBuilder sb = new StringBuilder("### Improvement suggestions (static analysis)\n\n");
        if (analysis.findings().isEmpty()) {
            sb.append("The static checks found no issues. Next level checks:\n\n");
        } else {
            for (StaticCodeAnalyzer.Finding f : analysis.findings()) {
                sb.append("- **Line ").append(f.line()).append(" · ").append(f.category()).append(":** ").append(f.message())
                        .append(" *Suggestion:* ").append(f.suggestion()).append("\n");
            }
        }
        sb.append("\n### General improvement checklist\n\n");
        sb.append("- **Naming:** variables and methods should reveal intent (`totalPrice`, not `tp`).\n");
        sb.append("- **Small functions:** one method = one responsibility; extract helpers when a method exceeds ~25 lines.\n");
        sb.append("- **Early returns:** validate inputs first and return early to reduce nesting.\n");
        sb.append("- **Error handling:** throw meaningful exceptions with messages; never swallow exceptions.\n");
        sb.append("- **Performance:** ").append(analysis.maxLoopDepth() >= 2 ? "your nested loops are the first optimisation target — look for a HashMap or sorting-based approach." : "state the time and space complexity in a comment and check for unnecessary repeated work.").append("\n");
        sb.append("- **Readability:** ").append(analysis.commentLines() == 0 ? "add short comments/Javadoc explaining *why*, not *what*." : "good that you added comments — make sure they explain *why*.").append("\n");
        sb.append("- **Security:** never concatenate user input into SQL; use placeholders; no hard-coded secrets.\n");
        return sb.toString();
    }

    private String chat(String message, String code, List<SkillDtos.SkillScoreDto> skills) {
        if (code != null && !code.isBlank() && (message == null || message.isBlank() || message.toLowerCase(Locale.ROOT).matches(".*(this|code|explain|bug|wrong|why).*"))) {
            return explain(message == null ? "" : message, code, guessLanguage(code), skills);
        }
        String concept = findConcept(message);
        if (concept != null) {
            return "### " + concept + "\n\n" + CONCEPTS.get(concept) + "\n\n" + adaptiveNote(skills);
        }
        return "### Let's work through it together\n\nI'm your SkillBridge coding mentor. I don't just hand out answers — I help you understand.\n\n"
                + "Pick a mode for the best help:\n\n- **Explain My Code** — paste code and I'll walk through it line by line.\n- **Find My Bug** — share failing code (and the error) for a static bug inspection.\n- **Give Me Hints** — describe the problem and get progressive hints.\n- **Improve My Code** — get structure, naming, performance and security suggestions.\n\n"
                + "Or ask me directly about Java, OOP, DSA, SQL, Spring Boot, REST APIs, React or Git.\n\n" + adaptiveNote(skills);
    }

    // ------------------------------------------------------------------ helpers

    private String adaptiveNote(List<SkillDtos.SkillScoreDto> skills) {
        if (skills == null || skills.isEmpty()) {
            return "";
        }
        List<SkillDtos.SkillScoreDto> weak = skills.stream()
                .filter(s -> s.practicalEvidence() > 0 && s.practicalScore() < 60)
                .sorted((a, b) -> Double.compare(a.practicalScore(), b.practicalScore()))
                .limit(2).toList();
        if (weak.isEmpty()) {
            return "";
        }
        SkillDtos.SkillScoreDto first = weak.get(0);
        StringBuilder sb = new StringBuilder("---\n**Personalised for you:** your skill profile shows **").append(first.name())
                .append("** at ").append(first.practicalScore()).append("/100 practical");
        if (first.theoryScore() > first.practicalScore() + 15) {
            sb.append(" while your theory is ").append(first.theoryScore())
                    .append("/100 — so you understand it conceptually but need more hands-on practice. Try applying this in a small exercise before moving on.");
        } else {
            sb.append(". Go slow here, use the hint mode, and practise one small example end-to-end.");
        }
        if (weak.size() > 1) {
            sb.append(" Also keep an eye on **").append(weak.get(1).name()).append("**.").append("");
        }
        return sb.toString();
    }

    private String findConcept(String message) {
        if (message == null) {
            return null;
        }
        String lower = message.toLowerCase(Locale.ROOT);
        String bestKey = null;
        for (String key : CONCEPTS.keySet()) {
            if (lower.contains(key) && (bestKey == null || key.length() > bestKey.length())) {
                bestKey = key;
            }
        }
        return bestKey;
    }

    private String extractCodeFromMessage(String message) {
        if (message == null) {
            return null;
        }
        Matcher m = Pattern.compile("```[a-zA-Z]*\\R?([\\s\\S]*?)```").matcher(message);
        if (m.find()) {
            return m.group(1);
        }
        return null;
    }

    private String guessLanguage(String code) {
        if (code == null || code.isBlank()) {
            return "java";
        }
        if (code.contains("def ") && code.contains(":")) {
            return "python";
        }
        if (code.contains("function ") || code.contains("=>") || code.contains("const ") || code.contains("console.log")) {
            return "javascript";
        }
        return "java";
    }

    private String describeLine(String line, String language) {
        String l = line.toLowerCase(Locale.ROOT);
        if (l.startsWith("import ") || l.startsWith("package ")) return "pulls in the types/package this file needs.";
        if (l.startsWith("public class") || l.startsWith("class ") || l.startsWith("public static class")) return "declares a class — the blueprint for objects, bundling data (fields) and behaviour (methods).";
        if (l.contains("interface ")) return "declares an interface — a contract that implementing classes must fulfil.";
        if (l.contains("enum ")) return "declares an enum — a fixed set of named constants.";
        if (l.startsWith("@override")) return "tells the compiler (and readers) that the next method overrides a superclass method.";
        if (l.startsWith("@")) return "an annotation that adds metadata or behaviour processed by the framework/compiler.";
        if (l.matches(".*\\b(for|while)\\s*\\(.*") || l.startsWith("for ") || l.startsWith("while ")) return "starts a loop; the loop variable changes each iteration so the body repeats until the condition becomes false.";
        if (l.startsWith("if ") || l.startsWith("if(") || l.startsWith("} else if") || l.startsWith("else if")) return "a conditional branch — the block runs only when the condition is true.";
        if (l.equals("else {") || l.startsWith("else ")) return "the fallback branch when the matching `if` condition was false.";
        if (l.startsWith("return ")) return "ends the method and hands the computed value back to the caller.";
        if (l.startsWith("switch") || l.startsWith("case ")) return "selects one branch based on the value of an expression.";
        if (l.startsWith("try") || l.startsWith("catch") || l.startsWith("finally")) return "exception handling: risky code is attempted, failures are caught and optionally cleaned up.";
        if (l.contains("throw new")) return "creates and throws an exception to signal an error condition to the caller.";
        if (l.contains("system.out.print")) return "prints text to the console — fine for practice, use logging in real applications.";
        if (l.contains("new ") && l.contains("(")) return "creates (instantiates) a new object using a constructor.";
        if (l.contains("+=") || l.contains("++") || l.contains("--")) return "updates a variable using its current value (accumulating or counting).";
        if (l.matches(".*\\w+\\s*\\(.*\\).*\\{?") && !l.contains("=") && !l.endsWith(";")) return "declares or calls a method — a named block of reusable logic.";
        if (l.startsWith("private ") || l.startsWith("public ") || l.startsWith("protected ") || l.startsWith("static ")) {
            if (l.contains("(")) return "declares a method with an access modifier controlling who can call it.";
            return "declares a field (state) with an access modifier — `private` keeps it encapsulated inside the class.";
        }
        if (l.endsWith(";")) return "a statement that performs one action (assignment, method call or declaration).";
        if (l.equals("}")) return "closes the block opened earlier, ending its scope.";
        if (l.equals("{") || l.endsWith("{")) return "opens a new block (class, method or control-flow body).";
        return "an executable statement contributing to the method's logic.";
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max) + "…";
    }
}
