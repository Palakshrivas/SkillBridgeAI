package com.skillbridge.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillbridge.entity.Role;
import com.skillbridge.entity.User;
import com.skillbridge.entity.enums.RoleName;
import com.skillbridge.repository.RoleRepository;
import com.skillbridge.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end API journey against an in-memory H2 database with demo seeding disabled.
 * Covers registration, the three core innovations, readiness, portfolio, admin protections and security.
 * No network calls are made: AI and Judge0 fall back to clearly labelled demo behaviour.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JourneyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private JsonNode call(MockHttpServletRequestBuilder builder, String token, Object body, int expectedStatus) throws Exception {
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(json(body));
        }
        MvcResult result = mockMvc.perform(builder).andExpect(status().is(expectedStatus)).andReturn();
        String content = result.getResponse().getContentAsString();
        return content == null || content.isBlank() ? objectMapper.nullNode() : objectMapper.readTree(content);
    }

    private JsonNode getJson(String url, String token) throws Exception {
        return call(get(url), token, null, 200);
    }

    private JsonNode postJson(String url, String token, Object body) throws Exception {
        return call(post(url), token, body, 200);
    }

    @Test
    void unauthenticatedRequestsAreRejected() throws Exception {
        call(get("/api/dashboard"), null, null, 401);
        call(get("/api/skill-gap"), null, null, 401);
        call(get("/api/admin/stats"), null, null, 401);
    }

    @Test
    void platformStatusClearlyReportsDemoModeWhenNotConfigured() throws Exception {
        JsonNode status = getJson("/api/platform/status", null);
        assertFalse(status.get("aiLive").asBoolean());
        assertFalse(status.get("judge0Configured").asBoolean());
        assertEquals("DEMO", status.get("aiMode").asText());
        assertEquals("STATIC_ONLY", status.get("executionMode").asText());
        assertTrue(status.get("notice").asText().contains("DEMO MODE"));
    }

    @Test
    void fullStudentJourneyProducesEvidenceBasedResults() throws Exception {
        String email = "journey.student@example.com";
        JsonNode reg = call(post("/api/auth/register"), null,
                Map.of("fullName", "Journey Student", "email", email, "password", "Journey@1234"), 201);
        String token = reg.get("token").asText();
        assertTrue(reg.get("user").get("roles").toString().contains("STUDENT"));
        assertFalse(reg.get("user").get("demo").asBoolean());

        // Profile update completes onboarding
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("fullName", "Journey Student");
        profile.put("email", email);
        profile.put("degree", "B.Tech");
        profile.put("college", "Test College");
        profile.put("branch", "CSE");
        profile.put("semester", 6);
        profile.put("cgpa", 8.1);
        profile.put("programmingLanguages", List.of("Java", "SQL"));
        profile.put("technicalSkills", List.of("Java"));
        profile.put("careerGoal", "Java Backend Developer");
        profile.put("previousProjects", "");
        JsonNode updated = call(put("/api/profile"), token, profile, 200);
        assertEquals("B.Tech", updated.get("degree").asText());
        assertTrue(updated.get("onboardingCompleted").asBoolean());

        // Fresh account has no fabricated scores
        JsonNode freshDash = getJson("/api/dashboard", token);
        assertFalse(freshDash.get("assessed").asBoolean());
        assertEquals(0.0, freshDash.get("overallSkillScore").asDouble(), 0.001);
        JsonNode freshReadiness = getJson("/api/readiness", token);
        assertFalse(freshReadiness.get("hasEvidence").asBoolean());
        assertEquals("Not assessed", freshReadiness.get("level").asText());

        // --- Skill Assessment ---
        JsonNode start = call(post("/api/assessments/start?type=DIAGNOSTIC"), token, null, 201);
        long assessmentId = start.get("summary").get("id").asLong();
        Map<String, String> answers = new LinkedHashMap<>();
        for (JsonNode q : start.get("theoryQuestions")) {
            answers.put(String.valueOf(q.get("id").asLong()), "0");
        }
        for (JsonNode q : start.get("practicalQuestions")) {
            answers.put(String.valueOf(q.get("id").asLong()),
                    "I would break the problem into steps, use a HashMap for O(n) lookups, handle edge cases and add unit tests to verify the logic.");
        }
        assertFalse(answers.isEmpty());
        JsonNode result = call(post("/api/assessments/" + assessmentId + "/submit"), token, Map.of("answers", answers), 200);
        assertTrue(result.has("theoryScore"));
        assertTrue(result.has("practicalScore"));
        assertTrue(result.has("narrative"));
        assertTrue(result.get("demo").asBoolean(), "narrative must be flagged demo when no AI provider is configured");
        assertFalse(result.get("aiGenerated").asBoolean());

        // --- Roadmap generated from the assessment ---
        JsonNode roadmap = getJson("/api/roadmap", token);
        assertTrue(roadmap.get("totalActivities").asInt() > 0);
        long activityId = roadmap.get("activities").get(0).get("id").asLong();
        JsonNode roadmapAfter = call(patch("/api/roadmap/activities/" + activityId), token, Map.of("status", "COMPLETED"), 200);
        assertEquals(1, roadmapAfter.get("completedActivities").asInt());
        assertTrue(roadmapAfter.get("progressPercent").asDouble() > 0);

        // --- Skill Gap Analyzer: evidence-based ---
        JsonNode gap = getJson("/api/skill-gap", token);
        assertTrue(gap.get("evidenceCount").asInt() > 0);
        boolean foundPractical = false;
        for (JsonNode skill : gap.get("skills")) {
            if ("Java Fundamentals".equals(skill.get("name").asText()) && skill.get("theoryEvidence").asInt() > 0) {
                foundPractical = true;
                assertTrue(skill.get("gap").asDouble() >= 0);
                assertNotNull(skill.get("status").asText());
            }
        }
        assertTrue(foundPractical, "Java Fundamentals should have theory evidence from the diagnostic assessment");

        // --- Coding Lab (demo mode: not executed, no evidence awarded) ---
        JsonNode challenges = getJson("/api/challenges", token);
        assertTrue(challenges.size() >= 8, "seeded challenge catalogue should be present");
        JsonNode twoSum = null;
        for (JsonNode c : challenges) {
            if ("two-sum".equals(c.get("slug").asText())) {
                twoSum = c;
            }
        }
        assertNotNull(twoSum, "two-sum challenge should be seeded");
        String code = "import java.util.*;\npublic class Main { public static void main(String[] args) { Scanner sc = new Scanner(System.in); "
                + "int n = sc.nextInt(); int[] a = new int[n]; for (int i = 0; i < n; i++) a[i] = sc.nextInt(); int t = sc.nextInt(); "
                + "for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) if (a[i] + a[j] == t) { System.out.println(i + \" \" + j); return; } } }";
        JsonNode run = postJson("/api/code/run", token, Map.of("language", "java", "code", code, "customInput", "4\n2 7 11 15\n9"));
        assertEquals("DEMO_NOT_EXECUTED", run.get("status").asText());
        assertTrue(run.get("demo").asBoolean());
        JsonNode submit = postJson("/api/challenges/" + twoSum.get("id").asLong() + "/submit", token, Map.of("language", "java", "code", code));
        assertEquals("DEMO_NOT_EXECUTED", submit.get("submission").get("status").asText());
        assertFalse(submit.get("accepted").asBoolean());
        assertTrue(submit.get("demo").asBoolean());
        JsonNode gapAfterCoding = getJson("/api/skill-gap", token);
        for (JsonNode skill : gapAfterCoding.get("skills")) {
            if ("Hashing & Collections".equals(skill.get("name").asText())) {
                assertEquals(0, skill.get("practicalEvidence").asInt(),
                        "an unexecuted demo submission must never award practical evidence");
            }
        }

        // --- AI Coding Mentor (deterministic demo engine, clearly labelled) ---
        JsonNode conversation = call(post("/api/mentor/conversations"), token,
                Map.of("mode", "CHAT", "topic", "How do I choose between an interface and an abstract class?"), 201);
        long conversationId = conversation.get("id").asLong();
        assertFalse(conversation.get("liveAi").asBoolean());
        JsonNode reply = postJson("/api/mentor/conversations/" + conversationId + "/messages", token,
                Map.of("content", "Can you give me a short Java example?"));
        assertTrue(reply.get("demo").asBoolean());
        assertTrue(reply.get("assistantMessage").get("content").asText().length() > 50);
        JsonNode convo = getJson("/api/mentor/conversations/" + conversationId, token);
        assertEquals(4, convo.get("messages").size());

        // --- Real-World Project Engine ---
        JsonNode templates = getJson("/api/projects/templates", token);
        assertTrue(templates.size() >= 7, "curated project blueprints should be seeded");
        JsonNode project = call(post("/api/projects/generate"), token, Map.of(
                "category", "JAVA", "difficulty", "EASY", "careerInterest", "Java Backend Developer",
                "preferredTechnologies", List.of("Java", "MySQL"), "customIdea", "Add a low-stock email alert"), 201);
        long projectId = project.get("id").asLong();
        assertTrue(project.get("milestones").size() >= 4);
        long firstMilestone = project.get("milestones").get(0).get("id").asLong();
        JsonNode afterMilestone = call(patch("/api/project-milestones/" + firstMilestone), token, Map.of("status", "COMPLETED"), 200);
        assertTrue(afterMilestone.get("progressPercent").asDouble() > 0);
        JsonNode evaluation = postJson("/api/projects/" + projectId + "/submit", token, Map.of(
                "githubUrl", "https://github.com/example/inventory-app",
                "documentationUrl", "", "deploymentUrl", "",
                "notes", "Implemented product add/update/delete/search, stock-in and stock-out movements, low-stock report, "
                        + "MySQL persistence with PreparedStatement and a menu-driven console UI. Added JUnit tests and a README."));
        assertTrue(evaluation.get("score").asDouble() > 0 && evaluation.get("score").asDouble() <= 100);
        assertTrue(evaluation.get("demo").asBoolean());
        assertTrue(evaluation.get("notice").asText().toLowerCase().contains("github"), "evaluation must state that the repo was not inspected");

        // --- Industry Simulator ---
        JsonNode overview = getJson("/api/simulator", token);
        assertTrue(overview.get("available").size() >= 6);
        String gitTemplateId = null;
        for (JsonNode s : overview.get("available")) {
            if ("GIT".equals(s.get("scenarioType").asText())) {
                gitTemplateId = String.valueOf(s.get("id").asLong());
            }
        }
        assertNotNull(gitTemplateId);
        JsonNode attempt = call(post("/api/simulator/scenarios/" + gitTemplateId + "/start"), token, null, 201);
        long attemptId = attempt.get("id").asLong();
        assertTrue(attempt.get("steps").size() >= 4);
        JsonNode simResult = postJson("/api/simulator/attempts/" + attemptId + "/submit", token, Map.of(
                "answer", "git checkout -b fix/payment-timeout then git push -u origin; git fetch and rebase on origin/main; "
                        + "git status and resolve conflict markers, git add and git rebase --continue; open pull request PR with title, "
                        + "test, reviewer and closes PROJ-142; commit, push same branch, reply and re-request review."));
        assertTrue(simResult.get("score").asDouble() >= 60);
        assertTrue(simResult.get("passed").asBoolean());

        // --- Code Review (static analysis, no code execution claimed) ---
        JsonNode review = call(post("/api/code-reviews"), token, Map.of(
                "title", "Order discount", "language", "java",
                "code", "public class OrderService { public double total(java.util.List<Double> items, String coupon) { double total = 0; "
                        + "for (Double p : items) { total += p; } if (coupon == \"SAVE10\") { total = total - total * 0.10; } return total - 500; } }",
                "context", "practice"), 201);
        assertEquals("NOT_RUN", review.get("automatedTestStatus").asText());
        assertTrue(review.get("overallScore").asDouble() < 100, "snippet with issues should lose points");
        assertTrue(review.get("findings").size() >= 2);
        for (JsonNode f : review.get("findings")) {
            assertEquals("STATIC_ANALYSIS", f.get("source").asText(), "no AI findings should appear in demo mode");
        }

        // --- Readiness & Progress Reports ---
        JsonNode readiness = getJson("/api/readiness", token);
        assertTrue(readiness.get("hasEvidence").asBoolean());
        assertTrue(readiness.get("overall").asDouble() > 0);
        assertEquals(7, readiness.get("dimensions").size());
        assertTrue(readiness.get("history").size() >= 1);
        JsonNode report = call(post("/api/progress/reports"), token, Map.of("label", "Week 1 checkpoint"), 201);
        assertEquals("Week 1 checkpoint", report.get("periodLabel").asText());
        assertEquals(readiness.get("overall").asDouble(), report.get("readinessScore").asDouble(), 0.2);
        JsonNode reports = getJson("/api/progress/reports", token);
        assertTrue(reports.size() >= 1);

        // --- Portfolio (private by default, then made public) ---
        JsonNode portfolio = getJson("/api/portfolio", token);
        String slug = portfolio.get("slug").asText();
        assertFalse(portfolio.get("publicVisible").asBoolean());
        call(get("/api/portfolio/public/" + slug), null, null, 404);
        JsonNode updatedPortfolio = call(put("/api/portfolio"), token, Map.of(
                "headline", "Java Backend Developer (student)", "about", "Journey test portfolio",
                "githubUsername", "journey-student", "linkedinUrl", "", "publicVisible", true,
                "showEmail", false, "showProjects", true, "showScores", true), 200);
        assertTrue(updatedPortfolio.get("publicVisible").asBoolean());
        JsonNode publicView = getJson("/api/portfolio/public/" + slug, null);
        assertEquals("Journey Student", publicView.get("fullName").asText());
        assertTrue(publicView.get("email") == null || publicView.get("email").isNull() || publicView.get("email").asText().isEmpty(),
                "email must stay hidden when showEmail=false");
        assertTrue(publicView.get("projects").size() >= 1);

        // --- Role-based access: students cannot call admin APIs ---
        call(get("/api/admin/stats"), token, null, 403);
    }

    @Test
    void adminCanManageCatalogueAndProtectedAccounts() throws Exception {
        createAdminIfMissing();

        String adminToken = call(post("/api/auth/login"), null,
                Map.of("email", "it.admin@skillbridge.ai", "password", "Admin@1234"), 200).get("token").asText();
        String studentEmail = "admin.target." + System.nanoTime() + "@example.com";
        String studentToken = call(post("/api/auth/register"), null,
                Map.of("fullName", "Target Student", "email", studentEmail, "password", "Target@1234"), 201).get("token").asText();

        JsonNode stats = getJson("/api/admin/stats", adminToken);
        assertTrue(stats.get("totalStudents").asInt() >= 2);
        assertEquals(8, stats.get("totalChallenges").asInt());

        // Weights update is normalised
        Map<String, Object> weights = new LinkedHashMap<>();
        weights.put("coding", 30);
        weights.put("problemSolving", 20);
        weights.put("projectDevelopment", 20);
        weights.put("debugging", 10);
        weights.put("databaseApi", 10);
        weights.put("workflow", 5);
        weights.put("communication", 5);
        JsonNode savedWeights = call(put("/api/admin/settings/weights"), adminToken, Map.of("weights", weights), 200);
        assertEquals(0.30, savedWeights.get("coding").asDouble(), 0.001);
        double weightSum = 0;
        for (JsonNode w : savedWeights) {
            weightSum += w.asDouble();
        }
        assertEquals(1.0, weightSum, 0.001);
        call(put("/api/admin/settings/weights"), adminToken, Map.of("weights", Map.of("coding", 1)), 400);

        // Challenge CRUD
        Map<String, Object> challenge = new LinkedHashMap<>();
        challenge.put("title", "Count Vowels IT");
        challenge.put("description", "Count vowels in a string");
        challenge.put("category", "Java");
        challenge.put("difficulty", "EASY");
        challenge.put("primaryLanguage", "java");
        challenge.put("points", 10);
        challenge.put("skill", "Java Fundamentals");
        challenge.put("inputFormat", "A string");
        challenge.put("outputFormat", "An integer");
        challenge.put("starterCode", "public class Main {}");
        challenge.put("solutionHint", "Loop over characters");
        challenge.put("testCases", List.of(
                Map.of("input", "hello", "expectedOutput", "2", "hidden", false, "explanation", "e and o"),
                Map.of("input", "AEIOU", "expectedOutput", "5", "hidden", true, "explanation", "all vowels")));
        JsonNode created = call(post("/api/admin/challenges"), adminToken, challenge, 201);
        long challengeId = created.get("id").asLong();
        assertEquals(2, created.get("testCases").size());
        challenge.put("title", "Count Vowels IT (updated)");
        challenge.put("points", 15);
        JsonNode edited = call(put("/api/admin/challenges/" + challengeId), adminToken, challenge, 200);
        assertEquals("Count Vowels IT (updated)", edited.get("title").asText());
        JsonNode deleted = call(delete("/api/admin/challenges/" + challengeId), adminToken, null, 200);
        assertNotNull(deleted);

        // Content overview & challenge list
        JsonNode content = getJson("/api/admin/content", adminToken);
        assertEquals(17, content.size());
        JsonNode challengeRows = getJson("/api/admin/challenges", adminToken);
        assertEquals(8, challengeRows.size());

        // Account protections
        long adminId = userRepository.findByEmailIgnoreCase("it.admin@skillbridge.ai").orElseThrow().getId();
        call(put("/api/admin/users/" + adminId), adminToken, Map.of("enabled", false, "roles", List.of("ADMIN")), 400);
        call(put("/api/admin/users/" + adminId), adminToken, Map.of("enabled", true, "roles", List.of("STUDENT")), 400);

        // Disable -> login blocked; re-enable -> login works; delete -> login fails
        JsonNode studentRow = null;
        for (JsonNode row : getJson("/api/admin/stats", adminToken).get("students")) {
            if (studentEmail.equalsIgnoreCase(row.get("email").asText())) {
                studentRow = row;
            }
        }
        assertNotNull(studentRow, "registered student should be listed for admin");
        long studentUserId = studentRow.get("userId").asLong();
        long profileId = studentRow.get("profileId").asLong();
        JsonNode disabled = call(put("/api/admin/users/" + studentUserId), adminToken, Map.of("enabled", false, "roles", List.of("STUDENT")), 200);
        assertFalse(disabled.get("enabled").asBoolean());
        call(post("/api/auth/login"), null, Map.of("email", studentEmail, "password", "Target@1234"), 403);
        call(get("/api/dashboard"), studentToken, null, 401);

        call(put("/api/admin/users/" + studentUserId), adminToken, Map.of("enabled", true, "roles", List.of("STUDENT")), 200);
        call(post("/api/auth/login"), null, Map.of("email", studentEmail, "password", "Target@1234"), 200);

        call(delete("/api/admin/students/" + profileId), adminToken, null, 200);
        call(post("/api/auth/login"), null, Map.of("email", studentEmail, "password", "Target@1234"), 401);
    }

    private void createAdminIfMissing() {
        if (userRepository.findByEmailIgnoreCase("it.admin@skillbridge.ai").isPresent()) {
            return;
        }
        Role adminRole = roleRepository.findByName(RoleName.ADMIN).orElseThrow();
        User admin = new User();
        admin.setFullName("IT Admin");
        admin.setEmail("it.admin@skillbridge.ai");
        admin.setPasswordHash(passwordEncoder.encode("Admin@1234"));
        admin.setEnabled(true);
        admin.setDemo(false);
        admin.addRole(adminRole);
        userRepository.save(admin);
    }
}
