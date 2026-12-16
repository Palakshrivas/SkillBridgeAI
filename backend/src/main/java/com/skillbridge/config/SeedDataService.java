package com.skillbridge.config;

import com.skillbridge.dto.AssessmentDtos;
import com.skillbridge.dto.CodeReviewDtos;
import com.skillbridge.dto.ProjectDtos;
import com.skillbridge.dto.SimulationDtos;
import com.skillbridge.entity.*;
import com.skillbridge.entity.enums.*;
import com.skillbridge.repository.*;
import com.skillbridge.service.impl.*;
import com.skillbridge.util.JsonUtil;
import com.skillbridge.util.ProjectBlueprints;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Seeds the platform catalogue (roles, skills, challenges, simulation scenarios, project blueprints)
 * and — when the database is empty and skillbridge.seed.demo-data=true — a complete, clearly labelled
 * demo journey for the "Demo Student" account plus the admin account.
 *
 * Everything created for the demo student is flagged is_demo=true on the user and on derived AI/feedback
 * artefacts, and the demo journey only uses the same evidence-recording services as real usage.
 * No fake "live AI" or fake "executed code" results are created here.
 */
@Component
public class SeedDataService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDataService.class);
    public static final String DEMO_STUDENT_EMAIL = "demo.student@skillbridge.ai";
    public static final String DEMO_STUDENT_PASSWORD = "Demo@1234";
    public static final String ADMIN_EMAIL = "admin@skillbridge.ai";
    public static final String ADMIN_PASSWORD = "Admin@1234";

    private record TestSpec(String input, String expectedOutput, boolean hidden, String explanation) {
    }

    private final AppProperties properties;
    private final RoleRepository roleRepository;
    private final SkillRepository skillRepository;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final PlatformSettingRepository settingRepository;
    private final CodingChallengeRepository challengeRepository;
    private final IndustrySimulationRepository simulationRepository;
    private final ProjectRepository projectRepository;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final PortfolioProfileRepository portfolioRepository;
    private final PasswordEncoder passwordEncoder;
    private final SkillEvidenceService evidenceService;
    private final ReadinessService readinessService;
    private final AssessmentService assessmentService;
    private final ProjectService projectService;
    private final SimulationService simulationService;
    private final CodeReviewService codeReviewService;
    private final MentorService mentorService;

    public SeedDataService(AppProperties properties, RoleRepository roleRepository, SkillRepository skillRepository,
                           UserRepository userRepository, StudentProfileRepository studentProfileRepository,
                           PlatformSettingRepository settingRepository, CodingChallengeRepository challengeRepository,
                           IndustrySimulationRepository simulationRepository, ProjectRepository projectRepository,
                           CodingSubmissionRepository codingSubmissionRepository, PortfolioProfileRepository portfolioRepository,
                           PasswordEncoder passwordEncoder, SkillEvidenceService evidenceService, ReadinessService readinessService,
                           AssessmentService assessmentService, ProjectService projectService, SimulationService simulationService,
                           CodeReviewService codeReviewService, MentorService mentorService) {
        this.properties = properties;
        this.roleRepository = roleRepository;
        this.skillRepository = skillRepository;
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.settingRepository = settingRepository;
        this.challengeRepository = challengeRepository;
        this.simulationRepository = simulationRepository;
        this.projectRepository = projectRepository;
        this.codingSubmissionRepository = codingSubmissionRepository;
        this.portfolioRepository = portfolioRepository;
        this.passwordEncoder = passwordEncoder;
        this.evidenceService = evidenceService;
        this.readinessService = readinessService;
        this.assessmentService = assessmentService;
        this.projectService = projectService;
        this.simulationService = simulationService;
        this.codeReviewService = codeReviewService;
        this.mentorService = mentorService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Role studentRole = ensureRole(RoleName.STUDENT, "Student — learns, practises and builds an evidence-based portfolio");
        Role adminRole = ensureRole(RoleName.ADMIN, "Administrator — manages users, challenges, content and readiness weights");

        if (skillRepository.count() == 0) {
            skillRepository.saveAll(SkillEvidenceService.defaultCatalogue());
            log.info("Seeded {} skills from the default catalogue", skillRepository.count());
        }
        if (settingRepository.findBySettingKey(ReadinessService.WEIGHTS_KEY).isEmpty()) {
            readinessService.updateWeights(ReadinessService.defaultWeights());
        }
        if (challengeRepository.count() == 0) {
            seedChallenges();
        }
        if (simulationRepository.findByStudentProfileIsNullOrderByIdAsc().isEmpty()) {
            seedSimulationTemplates();
        }
        if (projectRepository.findByTemplateTrueOrderByIdAsc().isEmpty()) {
            seedProjectTemplates();
        }

        if (userRepository.count() > 0) {
            log.info("Users already exist — skipping demo account and demo journey seeding");
            return;
        }
        if (!properties.getSeed().isDemoData()) {
            log.info("skillbridge.seed.demo-data=false — seeding only catalogue data (no demo accounts)");
            return;
        }

        // ---------------- Admin account ----------------
        User admin = new User();
        admin.setFullName("Platform Admin");
        admin.setEmail(ADMIN_EMAIL);
        admin.setPasswordHash(passwordEncoder.encode(ADMIN_PASSWORD));
        admin.setEnabled(true);
        admin.setDemo(true);
        admin.addRole(adminRole);
        userRepository.save(admin);

        // ---------------- Demo student account ----------------
        User demoUser = new User();
        demoUser.setFullName("Demo Student");
        demoUser.setEmail(DEMO_STUDENT_EMAIL);
        demoUser.setPasswordHash(passwordEncoder.encode(DEMO_STUDENT_PASSWORD));
        demoUser.setEnabled(true);
        demoUser.setDemo(true);
        demoUser.addRole(studentRole);
        userRepository.save(demoUser);

        StudentProfile profile = new StudentProfile();
        profile.setUser(demoUser);
        profile.setDegree("B.Tech");
        profile.setCollege("SkillBridge Institute of Technology (Demo Data)");
        profile.setBranch("CSE");
        profile.setSemester(7);
        profile.setCgpa(8.4);
        profile.setProgrammingLanguages("Java, SQL, JavaScript, React");
        profile.setTechnicalSkills("Java, DSA, SQL, React");
        profile.setCareerGoal("Java Full Stack Developer");
        profile.setPreviousProjects("Library Management Console App (academic mini project) and a static portfolio website");
        profile.setOnboardingCompleted(true);
        profile = studentProfileRepository.save(profile);
        demoUser.setStudentProfile(profile);
        userRepository.save(demoUser);
        evidenceService.ensureSkillRows(profile);

        seedDemoJourney(profile);
        log.info("Seeded demo accounts: {} / {} (STUDENT) and {} / {} (ADMIN) — all flagged as demo data",
                DEMO_STUDENT_EMAIL, DEMO_STUDENT_PASSWORD, ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    private Role ensureRole(RoleName name, String description) {
        return roleRepository.findByName(name).orElseGet(() -> roleRepository.save(new Role(name, description)));
    }

    // ================================================================== DEMO JOURNEY

    private void seedDemoJourney(StudentProfile profile) {
        // 1) Diagnostic assessment: strong theory, partial practical -> produces a realistic theory-to-practice gap,
        //    records skill evidence, generates the first roadmap and a readiness snapshot.
        Assessment assessment = assessmentService.createAssessment(profile, AssessmentType.DIAGNOSTIC, false);
        // Deterministic demo answers: theory correct, practical answers cover roughly half the rubric for alternate tasks
        // and are left blank for the others, mirroring a student who "knows the theory but has practised less".
        Map<Long, String> answers = demoAnswers(assessment);
        assessmentService.submitFor(profile, assessment.getId(), answers);

        // 2) Coding Lab: a clearly-labelled demo submission is stored for showcase, but NOT executed and NOT counted as evidence.
        seedDemoCodingSubmission(profile);

        // 3) AI Coding Mentor: deterministic demo conversations (flagged demo=true; never calls a live provider during seeding).
        mentorService.seedDemoConversation(profile, MentorMode.DEBUG, "Find my bug: off-by-one in binary search",
                "Find the bug in this binary search — it sometimes skips the last element.",
                "static int search(int[] a, int target) {\n"
                        + "    int low = 0, high = a.length;\n"
                        + "    while (low < high) {\n"
                        + "        int mid = (low + high) / 2;\n"
                        + "        if (a[mid] == target) return mid;\n"
                        + "        if (a[mid] < target) low = mid + 1;\n"
                        + "        else high = mid;\n"
                        + "    }\n"
                        + "    return -1;\n"
                        + "}", "java");
        mentorService.seedDemoConversation(profile, MentorMode.HINTS, "Hints: longest substring without repeating characters",
                "I want progressive hints for the longest substring without repeating characters problem. I don't want the full solution yet.",
                null, "java");

        // 4) Real-World Project Engine: generate from the curated full-stack blueprint, complete all milestones,
        //    submit links + requirement notes, run the deterministic evaluation (fills practical evidence for mapped skills).
        ProjectDtos.ProjectDetail project = projectService.generateFor(profile,
                new ProjectDtos.GenerateProjectRequest(ProjectCategory.FULL_STACK, Difficulty.MEDIUM,
                        "Java Full Stack Developer", List.of("Java 21", "Spring Boot", "MySQL 8", "React"),
                        null), false);
        projectService.startFor(profile, project.id());
        for (ProjectDtos.MilestoneDto m : project.milestones()) {
            projectService.updateMilestoneFor(profile, m.id(), MilestoneStatus.COMPLETED);
        }
        StringBuilder notes = new StringBuilder();
        notes.append("Demo sample submission. I implemented the following functional requirements:\n");
        for (String fr : project.functionalRequirements()) {
            notes.append("- ").append(fr).append("\n");
        }
        notes.append("\nAutomated tests: JUnit 5 unit tests cover the eligibility and duplicate-application rules and MockMvc integration tests cover the register -> login -> apply -> shortlist flow.\n");
        notes.append("Documentation: README with setup steps, architecture overview and API examples is in the repository.\n");
        notes.append("Deployment: Docker image built and deployed to a hosting provider; the frontend production build is served statically.\n");
        projectService.submitFor(profile, project.id(), new ProjectDtos.ProjectSubmitRequest(
                "https://github.com/demo-student/campus-recruitment-management-system",
                "https://github.com/demo-student/campus-recruitment-management-system#readme",
                "https://campus-recruitment-demo.example.com", notes.toString()), false);

        // 5) Industry Simulator: two strong attempts and one deliberately incomplete attempt.
        seedSimulation(profile, SimulationType.GIT, false);
        seedSimulation(profile, SimulationType.API, false);
        seedSimulation(profile, SimulationType.DEBUGGING, true);

        // 6) Code Review: static analysis of a realistic snippet with a couple of deliberate issues.
        String reviewSnippet = "import java.util.*;\n\n"
                + "public class OrderService {\n"
                + "    private final Map<String, Double> discounts = new HashMap<>();\n\n"
                + "    public OrderService() {\n"
                + "        discounts.put(\"SAVE10\", 0.10);\n"
                + "        discounts.put(\"SAVE20\", 0.20);\n"
                + "    }\n\n"
                + "    // Calculates the final payable amount for an order.\n"
                + "    public double calculateTotal(List<Double> items, String coupon, String customerType) {\n"
                + "        double total = 0;\n"
                + "        for (Double price : items) {\n"
                + "            if (price == null) {\n"
                + "                continue;\n"
                + "            }\n"
                + "            total += price;\n"
                + "        }\n"
                + "        if (coupon == \"SAVE10\") {\n"
                + "            total = total - total * 0.10;\n"
                + "        } else if (coupon == \"SAVE20\") {\n"
                + "            total = total - total * 0.20;\n"
                + "        }\n"
                + "        if (\"PREMIUM\".equals(customerType)) {\n"
                + "            total = total - 500;\n"
                + "        }\n"
                + "        try {\n"
                + "            total = Math.round(total * 100) / 100.0;\n"
                + "        } catch (Exception e) {\n"
                + "            e.printStackTrace();\n"
                + "        }\n"
                + "        return total;\n"
                + "    }\n"
                + "}\n";
        codeReviewService.reviewFor(profile, new CodeReviewDtos.CodeReviewRequest(
                "OrderService discount calculation (from my e-commerce module)", "java", reviewSnippet,
                "Extracted from the pricing module of my full-stack project; I want feedback on correctness and error handling."), false);

        // 7) Final weekly snapshot after all activities.
        readinessService.generateReport(profile, "Weekly progress snapshot", true);

        // 8) Public portfolio (demo sample data) so the public share link can be demonstrated immediately.
        PortfolioProfile portfolio = new PortfolioProfile();
        portfolio.setStudentProfile(profile);
        portfolio.setSlug("demo-student-" + profile.getId());
        portfolio.setHeadline("Java Full Stack Developer (in training) — B.Tech CSE");
        portfolio.setAbout("Demo sample portfolio. I am a final-year B.Tech CSE student targeting Java Full Stack Developer roles. "
                + "I use SkillBridge AI to turn theory into verified practical evidence: diagnostic assessments, coding practice, "
                + "simulated industry workflows, code reviews and full-stack project milestones.");
        portfolio.setGithubUsername("demo-student");
        portfolio.setLinkedinUrl("https://www.linkedin.com/in/demo-student");
        portfolio.setPublicVisible(true);
        portfolio.setShowEmail(false);
        portfolio.setShowProjects(true);
        portfolio.setShowScores(true);
        portfolioRepository.save(portfolio);
    }

    /**
     * Deterministic, realistic demo answers for the diagnostic assessment:
     * theory questions are answered correctly; practical tasks alternate between no answer and
     * an answer covering about half of the rubric groups.
     */
    private Map<Long, String> demoAnswers(Assessment assessment) {
        Map<Long, String> answers = new java.util.LinkedHashMap<>();
        for (AssessmentQuestion q : assessment.getQuestions()) {
            if (q.getSection() == AssessmentSection.THEORY) {
                answers.put(q.getId(), String.valueOf(q.getCorrectOption()));
            } else if (q.getOrderIndex() % 2 == 0) {
                String[] groups = q.getExpectedAnswer() == null ? new String[0] : q.getExpectedAnswer().split(";");
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < Math.max(1, groups.length / 2) && i < groups.length; i++) {
                    sb.append(groups[i].split("\\|")[0].trim()).append(". ");
                }
                answers.put(q.getId(), sb.toString().trim());
            }
        }
        return answers;
    }

    private void seedDemoCodingSubmission(StudentProfile profile) {
        CodingChallenge challenge = challengeRepository.findBySlug("two-sum").orElse(null);
        if (challenge == null) {
            return;
        }
        CodingSubmission submission = new CodingSubmission();
        submission.setStudentProfile(profile);
        submission.setChallenge(challenge);
        submission.setLanguage("java");
        submission.setSourceCode(challenge.getStarterCode());
        submission.setStatus(SubmissionStatus.DEMO_NOT_EXECUTED);
        submission.setPassedTests(0);
        submission.setTotalTests(challenge.getTestCases().size());
        submission.setFailureMessage("Seeded demo sample: Judge0 was not called for this submission, so it was NOT executed and adds no skill evidence.");
        submission.setDemo(true);
        submission.setSubmittedAt(Instant.now());
        codingSubmissionRepository.save(submission);
    }

    private void seedSimulation(StudentProfile profile, SimulationType type, boolean skipLastStep) {
        IndustrySimulation template = simulationRepository.findByStudentProfileIsNullOrderByIdAsc().stream()
                .filter(s -> s.getScenarioType() == type).findFirst().orElse(null);
        if (template == null) {
            return;
        }
        SimulationDtos.ScenarioDto attempt = simulationService.startFor(profile, template.getId());
        List<SimulationService.StepDef> steps = simulationService.parseSteps(template.getStepsJson());
        StringBuilder answer = new StringBuilder();
        int limit = skipLastStep ? Math.max(0, steps.size() - 1) : steps.size();
        for (int i = 0; i < limit; i++) {
            SimulationService.StepDef step = steps.get(i);
            answer.append(step.title()).append(": ");
            List<String> phrases = new ArrayList<>();
            for (String kp : step.keyPoints()) {
                phrases.add(kp.split("\\|")[0].trim());
            }
            answer.append(String.join(", ", phrases)).append(".\n");
        }
        simulationService.submitFor(profile, attempt.id(), answer.toString().trim());
    }

    // ================================================================== CATALOGUE

    private void seedChallenges() {
        String scannerStart = "import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n";
        String mainEnd = "    }\n}\n";

        saveChallenge("two-sum", "Two Sum", "DSA", Difficulty.EASY, "Hashing & Collections", 10,
                "Given an array of integers nums and an integer target, return the indices of the two numbers that add up to target. "
                        + "Each input has exactly one solution and you may not use the same element twice. Print the smaller index first.",
                "Line 1: n (number of elements)\nLine 2: n space-separated integers\nLine 3: target",
                "Two space-separated 0-based indices i j with i < j.",
                scannerStart
                        + "        int n = sc.nextInt();\n"
                        + "        int[] nums = new int[n];\n"
                        + "        for (int i = 0; i < n; i++) {\n"
                        + "            nums[i] = sc.nextInt();\n"
                        + "        }\n"
                        + "        int target = sc.nextInt();\n"
                        + "        // TODO: find the two indices (use a HashMap for O(n) time)\n"
                        + "        // Print the smaller index first, separated by a space\n"
                        + mainEnd,
                "Store each value's index in a HashMap as you scan. For nums[i], check whether target - nums[i] was already seen. "
                        + "To print the smaller index first, compare the two indices before printing.",
                new TestSpec("4\n2 7 11 15\n9", "0 1", false, "nums[0] + nums[1] = 2 + 7 = 9"),
                new TestSpec("3\n3 2 4\n6", "1 2", false, "nums[1] + nums[2] = 2 + 4 = 6"),
                new TestSpec("2\n3 3\n6", "0 1", true, "Equal values at different indices"));

        saveChallenge("reverse-string", "Reverse a String", "DSA", Difficulty.EASY, "Arrays & Strings", 10,
                "Read a line of text and print it reversed character by character.",
                "A single line containing a string (may include spaces).",
                "The reversed string on a single line.",
                "import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n"
                        + "        Scanner sc = new Scanner(System.in);\n"
                        + "        String s = sc.hasNextLine() ? sc.nextLine() : \"\";\n"
                        + "        // TODO: print the reversed string\n"
                        + "    }\n}\n",
                "Walk from the last character to the first, or use new StringBuilder(s).reverse().",
                new TestSpec("hello", "olleh", false, "Simple reversal"),
                new TestSpec("SkillBridge AI", "IA egdirBllikS", false, "Spaces are preserved"),
                new TestSpec("level", "level", true, "A palindrome reverses to itself"));

        saveChallenge("fizzbuzz", "FizzBuzz", "Java", Difficulty.EASY, "Java Fundamentals", 10,
                "For every number from 1 to n print: 'FizzBuzz' if divisible by 3 and 5, 'Fizz' if divisible by 3, 'Buzz' if divisible by 5, otherwise the number itself.",
                "A single integer n (1 <= n <= 1000).",
                "n lines, one value per line in order from 1 to n.",
                scannerStart
                        + "        int n = sc.nextInt();\n"
                        + "        for (int i = 1; i <= n; i++) {\n"
                        + "            // TODO: apply the FizzBuzz rules and print the result\n"
                        + "        }\n"
                        + mainEnd,
                "Check divisibility by 15 first (or check by 3 and 5 before printing the number) so 'FizzBuzz' takes priority.",
                new TestSpec("5", "1\n2\nFizz\n4\nBuzz", false, "Numbers 1 to 5"),
                new TestSpec("15", "1\n2\nFizz\n4\nBuzz\nFizz\n7\n8\nFizz\nBuzz\n11\nFizz\n13\n14\nFizzBuzz", false, "15 is divisible by both 3 and 5"),
                new TestSpec("3", "1\n2\nFizz", true, "Only one multiple of 3"));

        saveChallenge("palindrome-number", "Palindrome Number", "Java", Difficulty.EASY, "Java Fundamentals", 10,
                "Given an integer x, print true if x is a palindrome (reads the same forwards and backwards), otherwise print false. Negative numbers are not palindromes.",
                "A single integer x.",
                "The word true or false in lowercase.",
                scannerStart
                        + "        long x = sc.nextLong();\n"
                        + "        // TODO: check whether x reads the same forwards and backwards\n"
                        + mainEnd,
                "A negative number can never be a palindrome. Reverse the number mathematically and compare, or compare digits from both ends using a String.",
                new TestSpec("121", "true", false, "121 reversed is 121"),
                new TestSpec("-121", "false", false, "Negative numbers are not palindromes"),
                new TestSpec("10", "false", true, "Trailing zero breaks symmetry"));

        saveChallenge("valid-parentheses", "Valid Parentheses", "DSA", Difficulty.MEDIUM, "Problem Solving", 20,
                "Given a string containing only the characters '(', ')', '{', '}', '[' and ']', print true if the brackets are correctly opened and closed in the right order, otherwise false.",
                "A single line containing the bracket string s (1 <= |s| <= 10^4).",
                "The word true or false in lowercase.",
                "import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n"
                        + "        Scanner sc = new Scanner(System.in);\n"
                        + "        String s = sc.nextLine();\n"
                        + "        // TODO: validate the brackets using a stack\n"
                        + "    }\n}\n",
                "Push opening brackets onto a stack. For a closing bracket, the stack must not be empty and its top must be the matching opener. The stack must be empty at the end.",
                new TestSpec("()", "true", false, "Simple pair"),
                new TestSpec("([)]", "false", false, "Wrong nesting order"),
                new TestSpec("{[]}", "true", true, "Nested pairs in the right order"));

        saveChallenge("maximum-subarray", "Maximum Subarray", "DSA", Difficulty.MEDIUM, "Recursion & Dynamic Programming", 20,
                "Given an integer array nums, find the contiguous subarray with the largest sum and print that sum. The subarray must contain at least one element.",
                "Line 1: n (1 <= n <= 10^5)\nLine 2: n space-separated integers.",
                "A single integer: the maximum subarray sum.",
                scannerStart
                        + "        int n = sc.nextInt();\n"
                        + "        int[] nums = new int[n];\n"
                        + "        for (int i = 0; i < n; i++) {\n"
                        + "            nums[i] = sc.nextInt();\n"
                        + "        }\n"
                        + "        // TODO: Kadane's algorithm\n"
                        + mainEnd,
                "Kadane's algorithm: track the best sum ending at the current index as max(nums[i], current + nums[i]), and remember the best seen so far. Use long to avoid overflow.",
                new TestSpec("9\n-2 1 -3 4 -1 2 1 -5 4", "6", false, "Subarray [4, -1, 2, 1] sums to 6"),
                new TestSpec("1\n-5", "-5", false, "All negative values: pick the single largest element"),
                new TestSpec("5\n5 4 -1 7 8", "23", true, "Almost the whole array is optimal"));

        saveChallenge("move-zeroes", "Move Zeroes", "DSA", Difficulty.MEDIUM, "Two Pointers & Sliding Window", 20,
                "Given an integer array nums, move all 0s to the end while keeping the relative order of the non-zero elements. Print the resulting array separated by single spaces.",
                "Line 1: n (1 <= n <= 10^5)\nLine 2: n space-separated integers.",
                "The transformed array on one line, values separated by single spaces.",
                scannerStart
                        + "        int n = sc.nextInt();\n"
                        + "        int[] nums = new int[n];\n"
                        + "        for (int i = 0; i < n; i++) {\n"
                        + "            nums[i] = sc.nextInt();\n"
                        + "        }\n"
                        + "        // TODO: move zeroes to the end in-place, then print the array\n"
                        + mainEnd,
                "Use a write pointer: copy every non-zero value to nums[write++] in order, then fill the remaining positions with 0. Print all values with spaces in between.",
                new TestSpec("5\n0 1 0 3 12", "1 3 12 0 0", false, "Non-zero order preserved"),
                new TestSpec("1\n0", "0", false, "Single zero"),
                new TestSpec("4\n1 2 3 4", "1 2 3 4", true, "No zeroes to move"));

        saveChallenge("longest-unique-substring", "Longest Substring Without Repeating Characters", "DSA", Difficulty.MEDIUM, "Hashing & Collections", 25,
                "Given a string s, print the length of the longest substring that contains no repeating characters.",
                "A single line containing the string s (0 <= |s| <= 5 * 10^4), consisting of printable ASCII characters without spaces.",
                "A single integer: the length of the longest substring without repeating characters.",
                "import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n"
                        + "        Scanner sc = new Scanner(System.in);\n"
                        + "        String s = sc.hasNextLine() ? sc.nextLine() : \"\";\n"
                        + "        // TODO: sliding window with a HashMap<Character, Integer>\n"
                        + "    }\n}\n",
                "Keep a left pointer and a map from character to its last index. When a character repeats inside the window, move left to lastIndex + 1. Track the maximum window length.",
                new TestSpec("abcabcbb", "3", false, "'abc' has length 3"),
                new TestSpec("bbbbb", "1", false, "Only 'b' is unique"),
                new TestSpec("pwwkew", "3", true, "'wke' and 'kew' both have length 3"));
    }

    private void saveChallenge(String slug, String title, String category, Difficulty difficulty, String skillName, int points,
                               String description, String inputFormat, String outputFormat, String starterCode, String hint,
                               TestSpec... tests) {
        CodingChallenge c = new CodingChallenge();
        c.setSlug(slug);
        c.setTitle(title);
        c.setCategory(category);
        c.setDifficulty(difficulty);
        c.setSkill(skillRepository.findByNameIgnoreCase(skillName).orElse(null));
        c.setPoints(points);
        c.setPrimaryLanguage("java");
        c.setDescription(description);
        c.setInputFormat(inputFormat);
        c.setOutputFormat(outputFormat);
        c.setStarterCode(starterCode);
        c.setSolutionHint(hint);
        c.setDemo(false);
        int order = 1;
        for (TestSpec t : tests) {
            CodingTestCase tc = new CodingTestCase();
            tc.setChallenge(c);
            tc.setOrderIndex(order++);
            tc.setInput(t.input());
            tc.setExpectedOutput(t.expectedOutput());
            tc.setHidden(t.hidden());
            tc.setExplanation(t.explanation());
            c.getTestCases().add(tc);
        }
        challengeRepository.save(c);
    }

    private void seedSimulationTemplates() {
        saveScenario("Resolve a merge conflict and raise a pull request", SimulationType.GIT, Difficulty.MEDIUM,
                "You are working on the payment service. A bug fix is needed on a feature branch while a teammate has merged new commits into main. "
                        + "Walk through the Git commands and actions you would take from creating the branch to getting your pull request merged.",
                "A clean feature branch rebased on the latest main, a conflict resolved safely, and a descriptive pull request reviewed and updated.",
                List.of(
                        new SimulationService.StepDef("Create a feature branch",
                                "The ticket PROJ-142 asks you to fix a payment timeout. Write the Git commands to create and switch to a new branch named fix/payment-timeout and publish it to origin.",
                                "Start with git switch -c or git checkout -b from an up-to-date main, then push with the upstream flag.",
                                List.of("git checkout -b|git switch -c|checkout -b|switch -c", "fix/payment-timeout", "git push -u origin|git push --set-upstream|push -u", "git switch main|git checkout main|from main|up to date")),
                        new SimulationService.StepDef("Sync with the latest main",
                                "Main has moved ahead while you were working. Explain how you bring the latest main changes into your branch without creating messy history.",
                                "Fetch first, then rebase or merge your branch on top of origin/main.",
                                List.of("git fetch|git pull", "origin/main|origin main|main", "rebase|merge", "git pull --rebase|pull --rebase")),
                        new SimulationService.StepDef("Resolve a merge conflict",
                                "Your rebase stops with a conflict in PaymentService.java. Describe the exact steps to resolve it safely.",
                                "Check git status, open the file, look at the conflict markers, edit the code, stage it, then continue the rebase.",
                                List.of("git status", "conflict|<<<<<<<|=======|>>>>>>>", "open|edit|resolve|remove the markers", "git add", "git rebase --continue|--continue|git commit")),
                        new SimulationService.StepDef("Open a pull request",
                                "Your fix is pushed. What should your pull request contain so reviewers can approve it quickly?",
                                "Mention a clear title, what changed and why, how you tested it and link the ticket.",
                                List.of("pull request|PR", "title|summary|description|what changed", "test|how to verify|screenshot", "reviewer|review|assign", "PROJ-142|link|closes|fixes")),
                        new SimulationService.StepDef("Address review feedback",
                                "A reviewer requests a small change. Explain how you update the pull request without rewriting shared history.",
                                "Make the change locally, commit it, push to the same branch and reply to the comment.",
                                List.of("commit", "git push|push", "same branch|update the pull request|update the PR|automatically", "reply|respond|comment", "re-request|request review again|review again|resolve the conversation"))
                ));

        saveScenario("Debug a production NullPointerException in checkout", SimulationType.DEBUGGING, Difficulty.MEDIUM,
                "The checkout endpoint throws a NullPointerException for guest users who apply a coupon. A senior engineer asks you to take ownership of the bug "
                        + "from reproduction to prevention. Describe your debugging process step by step.",
                "A reproduced bug, an evidence-based root cause, a minimal fix and a regression test.",
                List.of(
                        new SimulationService.StepDef("Reproduce the bug",
                                "Explain how you would reproduce the bug reliably before changing any code.",
                                "Think about the exact inputs: user type, coupon state and request payload.",
                                List.of("reproduce|reproduce the bug|test case", "guest user|guest", "coupon", "logs|stack trace|request payload|environment|staging")),
                        new SimulationService.StepDef("Read the stack trace and logs",
                                "The stack trace points to OrderService.applyCoupon line 42. What do you look for first in the stack trace and logs?",
                                "Find the first frame in your own code and identify which reference is null.",
                                List.of("line 42|applyCoupon|first frame|top frame|caused by", "null|npe|nullpointer", "log|logging", "recent change|git log|git blame|commit|diff")),
                        new SimulationService.StepDef("Form a hypothesis and confirm the root cause",
                                "Describe how you form a hypothesis and confirm the root cause before fixing it.",
                                "Use a breakpoint or a focused test to verify which value is null and why.",
                                List.of("hypothesis", "breakpoint|debugger|reproduce", "couponrepository|findbycode|optional|orelse|null check|ispresent", "root cause")),
                        new SimulationService.StepDef("Fix the bug and prevent regressions",
                                "What is the fix and how do you prevent this bug from returning?",
                                "Handle the missing coupon explicitly, add a regression test for guest users and open a pull request.",
                                List.of("null check|optional|orelse|empty|not found", "unit test|test|regression test", "edge case|guest|invalid coupon", "pull request|review|monitor|alert"))
                ));

        saveScenario("Write unit tests for an order total calculator", SimulationType.TESTING, Difficulty.MEDIUM,
                "You have been asked to add automated tests to an OrderTotalCalculator that applies coupon discounts and premium membership benefits. "
                        + "Describe your test plan, how you structure the tests and how you keep them maintainable.",
                "A set of focused JUnit tests covering normal, boundary and invalid inputs plus maintainable test design.",
                List.of(
                        new SimulationService.StepDef("Identify test cases",
                                "Which categories of test cases would you list before writing code?",
                                "Cover the happy path, edge cases, invalid inputs and discount rules.",
                                List.of("happy path|normal case|valid order", "edge case|boundary", "invalid input|negative|empty", "discount|coupon")),
                        new SimulationService.StepDef("Structure the tests",
                                "How do you structure each unit test so failures are easy to diagnose?",
                                "Follow Arrange-Act-Assert / Given-When-Then with descriptive names.",
                                List.of("arrange|given", "act|when", "assert|then", "junit|@Test|assertEquals|assertThrows")),
                        new SimulationService.StepDef("Test edge cases and exceptions",
                                "Give examples of edge cases and exception cases you would test for the calculator.",
                                "Think about empty orders, rounding, zero totals and invalid discount values.",
                                List.of("empty|zero", "negative|throw|exception", "assertThrows|expected", "boundary|maximum|rounding")),
                        new SimulationService.StepDef("Keep tests maintainable",
                                "What practices keep a test suite fast, readable and trustworthy as it grows?",
                                "One behaviour per test, parameterized tests for tables of inputs, no shared mutable state.",
                                List.of("one behavior|one test|meaningful name|descriptive", "parameterized|@ParameterizedTest|repeat", "mock|mockito|test data", "fast|independent|deterministic|no shared state"))
                ));

        saveScenario("Review a teammate's pull request like a senior engineer", SimulationType.CODE_REVIEW, Difficulty.MEDIUM,
                "A teammate opens a 600-line pull request that adds a new payment endpoint and changes the database schema. Walk through how you review it: "
                        + "what you check, how you give feedback and how you conclude the review.",
                "A focused, respectful review that catches real risks and leaves the author with clear, actionable feedback.",
                List.of(
                        new SimulationService.StepDef("Read the context first",
                                "What do you look at before reading individual lines of the diff?",
                                "Start from the linked ticket, PR description and scope of the changed files.",
                                List.of("linked ticket|requirement|what the change does|description", "diff|files changed|scope", "small|focused|too large", "understand|context")),
                        new SimulationService.StepDef("Check correctness and security",
                                "List the technical things you verify in a pull request that touches payments and the database.",
                                "Think about logic, null handling, injection and authorization checks.",
                                List.of("correctness|logic|does it work|bug", "null|error handling|exception", "security|injection|authentication|authorization", "edge case|test")),
                        new SimulationService.StepDef("Give constructive feedback",
                                "How do you phrase comments so the author can act on them without feeling attacked?",
                                "Be specific, suggest alternatives, ask questions, label nitpicks and acknowledge good work.",
                                List.of("specific|concrete", "suggest|recommend|alternative|improvement", "question|ask|why", "praise|positive|good|kind|respectful", "nitpick|blocking|non-blocking|nit")),
                        new SimulationService.StepDef("Conclude the review",
                                "The author has addressed your comments. How do you finish the review?",
                                "Verify the changes, leave a summary and choose approve or request changes explicitly.",
                                List.of("approve|request changes|requested changes", "summary", "tests|verify|locally", "follow up|re-review|thank"))
                ));

        saveScenario("Design REST endpoints for a task manager API", SimulationType.API, Difficulty.MEDIUM,
                "Your team is building a task manager. Before writing code, design the REST resources, HTTP semantics, payload validation and security for the API.",
                "A consistent, secure REST design with correct status codes, validated DTOs and documentation.",
                List.of(
                        new SimulationService.StepDef("Model the resources",
                                "Which endpoints and URL structure would you define for tasks and projects?",
                                "Use plural nouns, e.g. /api/tasks, and HTTP verbs instead of verbs in the URL.",
                                List.of("/tasks|/api/tasks", "users|projects|lists", "GET|POST|PATCH|DELETE", "idempotent|nouns|plural|resource")),
                        new SimulationService.StepDef("Choose status codes",
                                "Which HTTP status codes would you return for create, read, validation failure, missing authentication and missing resources?",
                                "201 for creation, 200/204 for reads/deletes, 400/401/403/404 for client errors.",
                                List.of("201|created", "200|ok", "204|no content", "400|validation", "401|unauthorized|403|forbidden|404|not found")),
                        new SimulationService.StepDef("Design the payload and validation",
                                "What does the request body look like and how do you validate it and list tasks efficiently?",
                                "Use JSON DTOs with Bean Validation annotations and paginate list responses.",
                                List.of("json", "title|required|@notblank", "dueDate|priority|status", "dto|request|response", "pagination|page|size")),
                        new SimulationService.StepDef("Secure and document the API",
                                "How do you protect the API and make it easy for frontend developers to use?",
                                "Require JWT authentication, enforce ownership/roles and document with OpenAPI/Swagger.",
                                List.of("jwt|bearer|authentication", "role|authorization|admin|owner", "swagger|openapi|documentation", "rate limit|https|validation errors|error format"))
                ));

        saveScenario("Plan a sprint and handle a mid-sprint scope change", SimulationType.AGILE, Difficulty.EASY,
                "You are the scrum team member facilitating sprint planning for a student project. Halfway through the sprint, a stakeholder requests an urgent feature. "
                        + "Describe how you plan the sprint and handle the change.",
                "A realistic sprint plan with a clear goal, and a transparent, priority-based response to the scope change.",
                List.of(
                        new SimulationService.StepDef("Refine the backlog",
                                "What makes a backlog item ready to be pulled into a sprint?",
                                "Look for user stories with acceptance criteria, estimates and priorities.",
                                List.of("user story|acceptance criteria", "story point|estimate|planning poker", "priority|value|business", "dependencies|split|small")),
                        new SimulationService.StepDef("Plan the sprint",
                                "How do you decide how much work the team can commit to?",
                                "Base the commitment on capacity and velocity and agree a single sprint goal.",
                                List.of("capacity|velocity|team availability", "sprint goal", "commit|select stories|backlog", "buffer|realistic|not overload")),
                        new SimulationService.StepDef("Handle the urgent request",
                                "A stakeholder asks for an urgent new feature mid-sprint. What do you do?",
                                "Discuss priority and trade-offs with the product owner; negotiate what to swap or defer.",
                                List.of("product owner|stakeholder|priorit", "trade-off|swap|negotiate|defer", "blocker|risk|communicate", "scope|sprint goal")),
                        new SimulationService.StepDef("Communicate progress",
                                "How does the team keep everyone informed and improve every sprint?",
                                "Use daily stand-ups, a visible board and sprint review/retrospective.",
                                List.of("daily stand-up|standup|daily", "blockers|impediment", "board|jira|trello|update", "demo|retrospective|review"))
                ));
    }

    private void saveScenario(String title, SimulationType type, Difficulty difficulty, String description,
                              String expectedOutcome, List<SimulationService.StepDef> steps) {
        IndustrySimulation s = new IndustrySimulation();
        s.setStudentProfile(null);
        s.setTitle(title);
        s.setScenarioType(type);
        s.setDifficulty(difficulty);
        s.setDescription(description);
        s.setStepsJson(JsonUtil.toJson(steps));
        s.setExpectedOutcome(expectedOutcome);
        s.setStatus(SimulationStatus.AVAILABLE);
        s.setDemo(false);
        simulationRepository.save(s);
    }

    private void seedProjectTemplates() {
        List<ProjectBlueprints.Blueprint> blueprints = ProjectBlueprints.all();
        int index = 1;
        for (ProjectBlueprints.Blueprint bp : blueprints) {
            Project p = new Project();
            p.setStudentProfile(null);
            p.setTitle(bp.title());
            p.setSlug("template-" + index + "-" + bp.title().toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", ""));
            p.setCategory(bp.category());
            p.setDifficulty(bp.difficulty());
            p.setProblemStatement(bp.problemStatement());
            p.setBusinessUseCase(bp.businessUseCase());
            p.setTechnologies(String.join("\n", bp.technologies()));
            p.setFunctionalRequirements(String.join("\n", bp.functionalRequirements()));
            p.setNonFunctionalRequirements(String.join("\n", bp.nonFunctionalRequirements()));
            p.setDatabaseSchema(String.join("\n", bp.databaseSchema()));
            p.setApiEndpoints(String.join("\n", bp.apiEndpoints()));
            p.setTestingRequirements(String.join("\n", bp.testingRequirements()));
            p.setDeploymentRequirements(String.join("\n", bp.deploymentRequirements()));
            p.setEvaluationCriteria(String.join("\n", bp.evaluationCriteria()));
            p.setStatus(ProjectStatus.GENERATED);
            p.setTemplate(true);
            p.setDemo(false);
            p.setAiGenerated(false);
            List<ProjectBlueprints.MilestoneSpec> specs = bp.milestones();
            int n = specs.size();
            int baseWeight = n == 0 ? 0 : 100 / n;
            int assigned = 0;
            for (int i = 0; i < n; i++) {
                ProjectBlueprints.MilestoneSpec spec = specs.get(i);
                ProjectMilestone m = new ProjectMilestone();
                m.setProject(p);
                m.setOrderIndex(i + 1);
                m.setTitle(spec.title());
                m.setDescription(spec.description());
                m.setStatus(MilestoneStatus.PENDING);
                int weight = (i == n - 1) ? Math.max(0, 100 - assigned) : baseWeight;
                assigned += weight;
                m.setWeightPercent(weight);
                p.getMilestones().add(m);
            }
            projectRepository.save(p);
            index++;
        }
        log.info("Seeded {} curated project templates", blueprints.size());
    }
}
