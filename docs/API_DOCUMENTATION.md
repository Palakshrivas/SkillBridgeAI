# SkillBridge AI — REST API Documentation

- **Base URL:** `http://localhost:8080/api`
- **Content type:** `application/json` for every request and response
- **OpenAPI:** interactive Swagger UI at `http://localhost:8080/swagger-ui.html`; raw document at `http://localhost:8080/v3/api-docs`
- **Timestamps:** ISO-8601 UTC (`Instant`), e.g. `2026-12-16T17:26:51.287Z`
- **DTO-only API:** requests and responses are Java records; JPA entities are never serialised.

---

## 1. Authentication & Conventions

### 1.1 Bearer JWT

All endpoints except the public list in §2 require:

```
Authorization: Bearer <jwt>
```

The token is returned by register/login and expires after `JWT_EXPIRATION_MS` (default 24 h). Logout is client-side: discard the token. The frontend stores it under `localStorage['skillbridge.token']`.

A token stops working immediately when the account is disabled or deleted:

| Situation | HTTP | Message |
| --- | --- | --- |
| missing/invalid token | 401 | `Authentication required` or `Invalid or expired token` |
| existing token, account disabled | 401 | `This account has been disabled. Contact an administrator.` |
| login, account disabled | 403 | `This account has been disabled. Contact an administrator.` |
| bad credentials | 401 | `Invalid email or password` |
| student calls `/api/admin/**` | 403 | `You do not have permission to access this resource` |

### 1.2 Status codes used

| Code | Meaning |
| --- | --- |
| 200 | success (read/update/delete/login) |
| 201 | created (register, assessment start, mentor conversation, project generate, code review, progress report, simulator start, admin challenge create) |
| 400 | validation failure, malformed body, invalid state, self-lockout guard |
| 401 | unauthenticated / bad credentials / disabled-token rejection |
| 403 | forbidden (role or disabled account on login) |
| 404 | resource not found / not owned by caller / private public-portfolio |
| 405 | wrong HTTP method |
| 409 | conflict (e.g. email already registered) |
| 429 | rate limit exceeded |
| 500 | unexpected server error (details logged server-side only) |

### 1.3 Error envelope

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/auth/register",
  "timestamp": "2026-12-16T17:00:00Z",
  "fieldErrors": {
    "email": "Enter a valid email address",
    "password": "Password must be between 8 and 100 characters"
  }
}
```

`fieldErrors` is present only for Bean Validation failures. `message` is always safe to display.

### 1.4 Rate limits (HTTP 429 when exceeded)

| Endpoint group | Key | Limit |
| --- | --- | --- |
| `POST /auth/login` | email | 10 / 60 s |
| `POST /auth/register` | email | 10 / 60 s |
| `POST /auth/forgot-password` | email | 5 / 300 s |
| `POST /mentor/conversations`, `POST /mentor/conversations/{id}/messages` | user | 20 / 60 s |
| `POST /challenges/{id}/run`, `POST /code/run` | user | 30 / 60 s |
| `POST /challenges/{id}/submit` | user | 20 / 60 s |
| `POST /projects/generate` | user | 10 / 60 s |
| `POST /code-reviews` | user | 15 / 60 s |

### 1.5 Demo flags

AI- and execution-related responses may contain:

| Field | Meaning |
| --- | --- |
| `demo` | the artefact was produced by a deterministic demo engine or was not executed (never presented as live) |
| `aiGenerated` | a live LLM produced (part of) the content |
| `narrativeDemo` | the skill-gap narrative came from the demo engine |
| `demoAccount` | the current user is a seeded demo account |
| `notice` / `devNotice` | human-readable explanation of the demo/development behaviour |

The public status endpoint tells clients whether live AI and Judge0 are configured without exposing secrets.

---

## 2. Public Endpoints

### `GET /api/health`

Liveness probe.

```json
{
  "status": "UP",
  "service": "skillbridge-ai",
  "version": "1.0.0",
  "timestamp": "2026-12-16T17:55:45.226Z"
}
```

### `GET /api/platform/status`

Runtime integration status (no keys are ever returned).

```json
{
  "name": "SkillBridge AI",
  "version": "1.0.0",
  "aiLive": false,
  "aiProvider": "openai",
  "aiModel": "gpt-4o-mini",
  "judge0Configured": false,
  "executionMode": "STATIC_ONLY",
  "aiMode": "DEMO",
  "notice": "DEMO MODE: No AI provider key is configured. AI Mentor, narrative feedback and project generation fall back to SkillBridge's deterministic demo engine and are clearly labelled. DEMO MODE: Judge0 is not configured. Code is NOT executed; the Coding Lab performs static inspection only and does not award practical evidence."
}
```

---

## 3. Authentication — `/api/auth`

### `POST /api/auth/register` → **201**

```json
{ "fullName": "Ananya Sharma", "email": "ananya@example.com", "password": "Str0ngPass!" }
```

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9…",
  "tokenType": "Bearer",
  "expiresInMs": 86400000,
  "user": {
    "id": 12,
    "fullName": "Ananya Sharma",
    "email": "ananya@example.com",
    "roles": ["STUDENT"],
    "onboardingCompleted": false,
    "demo": false
  }
}
```

Errors: 400 validation; 409 email already registered.

### `POST /api/auth/login` → **200**

```json
{ "email": "demo.student@skillbridge.ai", "password": "Demo@1234" }
```

Returns the same `AuthResponse` shape as register. Errors: 401 bad credentials; 403 disabled account; 429 rate limit.

### `POST /api/auth/forgot-password` → **200**

```json
{ "email": "demo.student@skillbridge.ai" }
```

```json
{
  "message": "If an account exists for that email, password reset instructions have been generated.",
  "devResetToken": "9f0d…",
  "devNotice": "DEVELOPMENT MODE: no email provider is configured, so the reset token is returned here instead of being emailed. It expires in 30 minutes."
}
```

`devResetToken` is `null` when the email is unknown. No email is sent in this deployment; the token is explicitly labelled as development-only.

### `POST /api/auth/reset-password` → **200**

```json
{ "token": "9f0d…", "newPassword": "NewStr0ngPass!" }
```

```json
{ "message": "Password has been reset. You can now sign in." }
```

Errors: 400 invalid/expired token or validation failure.

### `GET /api/auth/me` → **200**

Returns `UserResponse` (`id`, `fullName`, `email`, `roles`, `onboardingCompleted`, `demo`).

### `POST /api/auth/logout` → **200**

```json
{ "message": "Logged out. Discard the token on the client." }
```

---

## 4. Profile & Skills

### `GET /api/profile` → **200**

`ProfileResponse`:

```json
{
  "id": 2,
  "fullName": "Demo Student",
  "email": "demo.student@skillbridge.ai",
  "degree": "B.Tech",
  "college": "SkillBridge Institute of Technology (Demo Data)",
  "branch": "CSE",
  "semester": 7,
  "cgpa": 8.4,
  "programmingLanguages": ["Java", "SQL", "JavaScript"],
  "technicalSkills": ["Java", "DSA", "SQL", "React"],
  "careerGoal": "Java Full Stack Developer",
  "previousProjects": "…",
  "onboardingCompleted": true,
  "learningStreak": 0,
  "demo": true,
  "lastActiveAt": "2026-12-16T17:26:50Z",
  "skills": [ /* SkillScoreDto[] — see §17 */ ]
}
```

### `PUT /api/profile` → **200**

```json
{
  "fullName": "Demo Student",
  "email": "demo.student@skillbridge.ai",
  "degree": "B.Tech",
  "college": "SkillBridge Institute of Technology",
  "branch": "CSE",
  "semester": 7,
  "cgpa": 8.4,
  "programmingLanguages": ["Java", "SQL", "JavaScript"],
  "technicalSkills": ["Java", "DSA", "SQL", "React"],
  "careerGoal": "Java Full Stack Developer",
  "previousProjects": "Optional free text"
}
```

All fields except `fullName`/`email` are optional. Validation: email format, semester 1–12, CGPA 0–10. Changing the email invalidates the current JWT subject — the frontend signs the user out. Returns the updated `ProfileResponse`.

### `POST /api/profile/change-password` → **200**

```json
{ "currentPassword": "Demo@1234", "newPassword": "NewDemo@1234" }
```

```json
{ "message": "Password changed successfully" }
```

Errors: 400 wrong current password or new password shorter than 8 characters.

### `GET /api/skills` → **200**

Returns the 17-skill catalogue: `[{ id, name, category, description }]`.

---

## 5. Dashboard

### `GET /api/dashboard` → **200**

Aggregates only stored data. Top-level fields:

| Field | Type | Notes |
| --- | --- | --- |
| `studentName`, `demoAccount` | string, boolean | identity |
| `assessed` | boolean | whether any assessment evidence exists |
| `overallSkillScore`, `overallTheory`, `overallPractical`, `gap` | number | evidence averages |
| `skills`, `weakest`, `strongest` | SkillScoreDto[] | evidence-backed |
| `codingSolved`, `codingSubmissions`, `acceptanceRate` | number | demo/`DEMO_NOT_EXECUTED` submissions are not counted as solved |
| `codingActivity` | `{label,value}[]` | per-challenge solved counts |
| `learningStreak`, `roadmapProgress`, `activitiesCompleted`, `activitiesTotal` | number | roadmap progress only |
| `projectProgress` | object | counts by status + active project |
| `nextActivity` | object | next roadmap activity and reason |
| `recentFeedback` | object[] | latest reviews/evaluations/results/notices |
| `progressHistory` | object[] | theory/practical/readiness points |
| `readiness` | ReadinessResponse | see §13 |
| `core` | object | module counters (`theoryToPracticeGap`, `assessmentsCompleted`, `codingAccepted`, `codingAttempts`, `mentorConversations`, `projectsGenerated`, `projectsEvaluated`, `codeReviews`, `simulationsCompleted`, `hasAssessment`) |
| `aiLive`, `judge0Configured`, `generatedAt` | boolean/instant | runtime status |

---

## 6. Assessment & Skill Gap Analyzer (Core Innovation 1)

### `GET /api/assessments` → **200**

`AssessmentSummary[]`:

```json
[{
  "id": 1,
  "type": "DIAGNOSTIC",
  "status": "COMPLETED",
  "startedAt": "2026-12-16T17:20:00Z",
  "completedAt": "2026-12-16T17:26:00Z",
  "theoryScore": 100.0,
  "practicalScore": 70.8,
  "gapScore": 29.2,
  "questionCount": 18,
  "answeredCount": 18,
  "demo": true
}]
```

### `POST /api/assessments/start?type=DIAGNOSTIC` → **201**

`type` is `DIAGNOSTIC` (default) or `FINAL`. Resumes an existing `IN_PROGRESS` paper of that type instead of creating a duplicate. Returns `AssessmentDetail`:

```json
{
  "summary": { /* AssessmentSummary */ },
  "theoryQuestions": [{
    "id": 10,
    "orderIndex": 1,
    "prompt": "Which collection guarantees unique keys?",
    "options": ["ArrayList", "HashMap", "HashSet", "LinkedList"],
    "skill": "Hashing & Collections",
    "skillCategory": "DSA",
    "difficulty": "EASY",
    "points": 5,
    "studentAnswer": null,
    "awardedPoints": null,
    "answered": false
  }],
  "practicalQuestions": [{
    "id": 30,
    "orderIndex": 1,
    "prompt": "Explain how you would debug a NullPointerException in production.",
    "rubric": ["logs", "stack trace", "reproduce", "null check", "test"],
    "skill": "Debugging",
    "skillCategory": "DEBUGGING",
    "difficulty": "MEDIUM",
    "points": 10,
    "studentAnswer": null,
    "awardedPoints": null,
    "answered": false
  }],
  "gradingNote": "Theory questions are graded by option index. Practical answers are graded deterministically by rubric keyword coverage (synonyms accepted)."
}
```

### `GET /api/assessments/{id}` → **200**

Returns the same `AssessmentDetail` for the caller's own assessment; 404 otherwise.

### `POST /api/assessments/{id}/submit` → **200**

```json
{ "answers": { "10": "2", "30": "I would check the logs, read the stack trace and reproduce locally…" } }
```

Answers are a map of **question id → answer string**. Theory answers are the option index as a string (`"0"`–`"3"`); practical answers are free text. The assessment must belong to the caller and be `IN_PROGRESS`.

Response `ResultResponse`:

```json
{
  "assessmentId": 1,
  "type": "DIAGNOSTIC",
  "theoryScore": 100.0,
  "practicalScore": 70.8,
  "gapScore": 29.2,
  "strongestSkills": ["Java Fundamentals"],
  "weakestSkills": ["Spring Boot"],
  "missingIndustrySkills": ["Docker"],
  "recommendedExercises": ["…"],
  "recommendedProjects": ["…"],
  "roadmapSummary": "…",
  "narrative": "…",
  "aiGenerated": false,
  "demo": true,
  "generatedAt": "2026-12-16T17:26:00Z",
  "theoryCorrect": 8,
  "theoryTotal": 8,
  "practicalPointsEarned": 46,
  "practicalPointsPossible": 65,
  "skillBreakdown": [ /* SkillScoreDto[] */ ]
}
```

Submitting updates skill evidence, regenerates the active roadmap and stores the result. If a live AI provider is configured the narrative is live (`aiGenerated=true`); otherwise it is deterministic and `demo=true`.

### `GET /api/assessments/{id}/result` → **200**

Returns the stored `ResultResponse` for a completed assessment; 400/404 if not completed or not owned.

### `GET /api/skill-gap` → **200**

`SkillGapReport` computed from current evidence:

```json
{
  "hasEvidence": true,
  "overallTheory": 100.0,
  "overallPractical": 70.8,
  "theoryToPracticeGap": 29.2,
  "skills": [ /* SkillScoreDto[] */ ],
  "strongest": [ /* SkillScoreDto[] */ ],
  "weakest": [ /* SkillScoreDto[] */ ],
  "missingIndustrySkills": ["Docker", "CI/CD"],
  "recommendedExercises": ["…"],
  "recommendedProjects": ["…"],
  "priorities": ["Close the theory→practice gap in SQL Joins & Queries", "…"],
  "narrative": "…",
  "narrativeDemo": true,
  "evidenceCount": 12,
  "generatedAt": "2026-12-16T17:26:00Z"
}
```

`narrativeDemo=false` only when a live AI produced the narrative.

---

## 7. Learning Roadmap

### `GET /api/roadmap` → **200**

Returns the active `RoadmapDto` or `null` if none exists.

```json
{
  "id": 1,
  "title": "Personalized 7-Week Roadmap",
  "summary": "…",
  "targetWeeks": 7,
  "active": true,
  "generatedAt": "2026-12-16T17:26:00Z",
  "demo": false,
  "progressPercent": 0,
  "totalActivities": 15,
  "completedActivities": 0,
  "weeks": [{
    "weekNumber": 1,
    "theme": "React Fundamentals",
    "totalActivities": 2,
    "completedActivities": 0,
    "activities": [{
      "id": 11,
      "weekNumber": 1,
      "title": "React Fundamentals — guided practice",
      "description": "…",
      "type": "PRACTICE",
      "status": "PENDING",
      "skill": "React Fundamentals",
      "skillCategory": "REACT",
      "estimatedHours": 3.0,
      "resourceUrl": "https://…",
      "completedAt": null
    }]
  }],
  "activities": [ /* flat ActivityDto[] */ ]
}
```

### `POST /api/roadmap/generate` → **200**

Body optional:

```json
{ "targetWeeks": 6 }
```

`targetWeeks` must be 4–16. The planner focuses on up to 4 weakest evidenced skills, fills to 6 focus weeks and adds a capstone week. Returns the new active `RoadmapDto`.

### `PATCH /api/roadmap/activities/{id}` → **200**

```json
{ "status": "COMPLETED" }
```

Allowed statuses: `PENDING`, `IN_PROGRESS`, `COMPLETED`. Returns the updated `RoadmapDto`. Completing activities changes roadmap progress but **does not** change skill scores.

---

## 8. Coding Lab

### `GET /api/challenges?category=DSA&difficulty=EASY&search=two` → **200**

All query params are optional. Returns `ChallengeSummary[]`:

```json
[{
  "id": 1,
  "slug": "two-sum",
  "title": "Two Sum",
  "difficulty": "EASY",
  "category": "DSA",
  "points": 10,
  "primaryLanguage": "java",
  "skill": "Hashing & Collections",
  "skillCategory": "DSA",
  "solved": false,
  "attempts": 1
}]
```

### `GET /api/challenges/{id}` → **200**

```json
{
  "summary": { /* ChallengeSummary */ },
  "description": "Given an array of integers nums and a target…",
  "inputFormat": "First line: n…",
  "outputFormat": "Print two indices…",
  "starterCode": "import java.util.*;\npublic class Main { … }",
  "solutionHint": "Use a hash map from value to index.",
  "sampleTestCases": [
    { "orderIndex": 1, "input": "4\n2 7 11 15\n9\n", "expectedOutput": "0 1", "hidden": false, "explanation": "…" }
  ],
  "hiddenTestCount": 2,
  "totalTestCases": 4,
  "languages": ["java", "python", "cpp", "javascript"]
}
```

Hidden test inputs/outputs are never returned.

### `POST /api/challenges/{id}/run` → **200**

```json
{ "language": "java", "code": "public class Main { … }", "customInput": "4\n2 7 11 15\n9\n" }
```

`RunResponse`:

```json
{
  "status": "DEMO_NOT_EXECUTED",
  "statusLabel": "Not executed (demo mode)",
  "stdout": null,
  "stderr": null,
  "compileOutput": null,
  "timeMs": null,
  "memoryKb": null,
  "demo": true,
  "message": "Judge0 is not configured. Your code was NOT executed. Static checks only."
}
```

With Judge0 configured, `status` is the normalised execution status (`ACCEPTED`, `WRONG_ANSWER`, `COMPILATION_ERROR`, `RUNTIME_ERROR`, `TIME_LIMIT_EXCEEDED`, …) and stdout/stderr/timing are populated.

### `POST /api/challenges/{id}/submit` → **200**

Same request body. Runs **all** test cases (sample + hidden) and stores the submission.

```json
{
  "submission": {
    "id": 9,
    "challengeId": 1,
    "challengeTitle": "Two Sum",
    "language": "java",
    "status": "DEMO_NOT_EXECUTED",
    "passedTests": 0,
    "totalTests": 0,
    "executionTimeMs": null,
    "memoryKb": null,
    "stdout": null,
    "stderr": null,
    "compilerOutput": null,
    "failureMessage": "Judge0 is not configured. Code was not executed; no tests were run.",
    "sourceCode": "…",
    "demo": true,
    "submittedAt": "2026-12-16T17:26:51Z"
  },
  "tests": [],
  "accepted": false,
  "message": "DEMO_NOT_EXECUTED — no test cases were run.",
  "demo": true
}
```

Only genuinely executed submissions (Judge0 configured, `demo=false`, `totalTests>0`) record practical evidence. A demo submission records **no** skill evidence.

### `POST /api/code/run` → **200**

Runs a standalone snippet with optional custom input; same request/response as challenge run. No submission is stored.

### `GET /api/submissions` → **200**

Returns the caller's `SubmissionDto[]` (includes `sourceCode`), newest first.

---

## 9. AI Coding Mentor (Core Innovation 2)

### `GET /api/mentor/conversations` → **200**

`ConversationSummary[]`: `{ id, title, mode, demo, lastMessageAt, createdAt, messageCount, preview }`.

### `POST /api/mentor/conversations` → **201**

```json
{
  "mode": "DEBUG",
  "title": "NullPointerException in OrderService",
  "code": "public double total(List<Item> items) { … }",
  "language": "java",
  "topic": "Why do I get a NullPointerException here?"
}
```

`mode` ∈ `EXPLAIN | DEBUG | HINTS | IMPROVE | CHAT`. If `code` or `topic` is supplied, the mentor replies immediately. Returns `ConversationDetail`:

```json
{
  "id": 3,
  "title": "NullPointerException in OrderService",
  "mode": "DEBUG",
  "demo": true,
  "liveAi": false,
  "createdAt": "2026-12-16T17:26:00Z",
  "updatedAt": "2026-12-16T17:26:01Z",
  "messages": [
    { "id": 11, "role": "USER", "content": "…", "demo": false, "createdAt": "…" },
    { "id": 12, "role": "ASSISTANT", "content": "…", "demo": true, "createdAt": "…" }
  ]
}
```

### `GET /api/mentor/conversations/{id}` → **200**

Returns `ConversationDetail` for the caller's conversation; 404 otherwise.

### `POST /api/mentor/conversations/{id}/messages` → **200**

```json
{ "content": "Show me the first step to reproduce it.", "code": "…", "language": "java" }
```

`MentorReply`:

```json
{
  "conversationId": 3,
  "userMessage": { /* MessageDto */ },
  "assistantMessage": { /* MessageDto */ },
  "demo": true,
  "notice": "DEMO MODE - generated locally by SkillBridge's deterministic demo engine, not by a live LLM.",
  "suggestedFollowUps": ["Add a null check and retry", "Write a failing test first"]
}
```

### `DELETE /api/mentor/conversations/{id}` → **200**

```json
{ "message": "Conversation deleted" }
```

---

## 10. Real-World Project Engine (Core Innovation 3)

### `GET /api/projects` → **200**

Returns the caller's generated projects as `ProjectSummary[]` (no templates).

### `GET /api/projects/templates` → **200**

Returns the curated project library as `ProjectSummary[]` (`template=true`). Templates are read-only blueprints; generate your own copy to work on one.

`ProjectSummary`:

```json
{
  "id": 4,
  "title": "Campus Recruitment Management System",
  "slug": "campus-recruitment-management-system",
  "category": "SPRING_BOOT",
  "difficulty": "MEDIUM",
  "status": "EVALUATED",
  "progressPercent": 100,
  "milestoneCount": 5,
  "completedMilestones": 5,
  "template": false,
  "demo": true,
  "aiGenerated": false,
  "createdAt": "2026-12-16T17:26:00Z",
  "startedAt": "2026-12-16T17:26:10Z"
}
```

### `POST /api/projects/generate` → **201**

```json
{
  "category": "FULL_STACK",
  "difficulty": "MEDIUM",
  "careerInterest": "Java Full Stack Developer",
  "preferredTechnologies": ["Java", "Spring Boot", "React", "MySQL"],
  "customIdea": "Optional idea; overrides the generated theme"
}
```

All fields optional. With live AI the project is generated by the LLM; otherwise a blueprint matching the request is used and `demo=true, aiGenerated=false`. Returns `ProjectDetail`:

```json
{
  "id": 4,
  "title": "Campus Recruitment Management System",
  "slug": "campus-recruitment-management-system",
  "category": "SPRING_BOOT",
  "difficulty": "MEDIUM",
  "status": "GENERATED",
  "problemStatement": "…",
  "businessUseCase": "…",
  "technologies": ["Java 21", "Spring Boot", "MySQL 8", "React"],
  "functionalRequirements": ["Students can register and upload a resume", "…"],
  "nonFunctionalRequirements": ["Role-based access control", "…"],
  "databaseSchema": ["students(id, name, email, …)", "…"],
  "apiEndpoints": ["POST /api/auth/register", "…"],
  "testingRequirements": ["…"],
  "deploymentRequirements": ["…"],
  "evaluationCriteria": ["…"],
  "progressPercent": 0,
  "template": false,
  "demo": true,
  "aiGenerated": false,
  "createdAt": "…",
  "startedAt": null,
  "milestones": [{
    "id": 21,
    "orderIndex": 1,
    "title": "Project setup and schema",
    "description": "…",
    "status": "PENDING",
    "weightPercent": 20,
    "completedAt": null
  }],
  "latestSubmission": null,
  "submissions": []
}
```

### `GET /api/projects/{id}` → **200**

Returns `ProjectDetail` for the caller's project **or** a library template. Other students' projects → 404.

### `POST /api/projects/{id}/start` → **200**

Moves `GENERATED` → `IN_PROGRESS` and returns the updated `ProjectDetail`.

### `PATCH /api/project-milestones/{milestoneId}` → **200**

```json
{ "status": "COMPLETED" }
```

Allowed: `PENDING`, `IN_PROGRESS`, `COMPLETED`. Returns the updated `ProjectDetail`; progress is recomputed from milestone weights.

### `POST /api/projects/{id}/submit` → **200**

```json
{
  "githubUrl": "https://github.com/demo-student/campus-recruitment",
  "documentationUrl": "https://github.com/demo-student/campus-recruitment#readme",
  "deploymentUrl": "https://campus-recruitment-demo.example.com",
  "notes": "Implemented student registration, JWT auth, job posting and application tracking. Added integration tests and a README with setup steps."
}
```

`githubUrl` is required and must start with `http://` or `https://`. The submission is stored and evaluated immediately. Response `ProjectEvaluationResponse`:

```json
{
  "submission": { /* ProjectSubmissionDto */ },
  "score": 100.0,
  "feedback": "Strong submission. Milestones complete, artefacts provided and requirements referenced in your notes. NOTE: the GitHub repository was not fetched — this evaluation is based on your milestone progress, artefacts and notes only.",
  "coverage": [
    { "requirement": "Students can register and upload a resume", "status": "MET", "evidence": "notes mention registration and resume" }
  ],
  "actionItems": ["…"],
  "aiGenerated": false,
  "demo": true,
  "notice": "Deterministic evaluation. GitHub was NOT inspected."
}
```

Evaluation formula: 45% milestone progress + 15% artefact completeness + 20% functional-requirement keyword coverage in notes + 20% documentation/notes quality. The project becomes `EVALUATED`, practical evidence is recorded and a readiness snapshot is generated.

### `POST /api/projects/{id}/submissions/{submissionId}/evaluate` → **200**

Re-runs the deterministic evaluation for a stored submission and returns the same `ProjectEvaluationResponse`.

---

## 11. Industry Workflow Simulator

### `GET /api/simulator` → **200**

```json
{
  "available": [{
    "id": 1,
    "title": "Production bug triage under pressure",
    "scenarioType": "DEBUGGING",
    "difficulty": "MEDIUM",
    "description": "…",
    "steps": [{ "index": 1, "title": "Reproduce the issue", "instruction": "…", "hint": "…", "keyPoints": [] }],
    "expectedOutcome": "…",
    "status": "AVAILABLE",
    "submittedAnswer": null,
    "score": null,
    "feedback": null,
    "demo": false,
    "startedAt": null,
    "completedAt": null
  }],
  "attempts": [ /* ScenarioDto[] with status IN_PROGRESS/COMPLETED */ ]
}
```

Templates hide `keyPoints` (empty arrays); they are revealed per step in the grading result.

### `POST /api/simulator/scenarios/{templateId}/start` → **201**

Clones the template into a student attempt and returns its `ScenarioDto`.

### `POST /api/simulator/attempts/{attemptId}/submit` → **200**

```json
{ "answer": "First I would reproduce the bug locally, check the logs and stack trace, …" }
```

```json
{
  "simulationId": 12,
  "score": 81.3,
  "passed": true,
  "stepCoverage": [{
    "title": "Reproduce the issue",
    "covered": true,
    "matchedKeyPoints": ["reproduce", "logs"],
    "missedKeyPoints": ["feature flag"]
  }],
  "feedback": "…",
  "improvements": ["Mention how you would prevent regressions with a test."],
  "completedAt": "2026-12-16T17:26:00Z"
}
```

Pass mark is 60. Grading is deterministic keyword coverage with synonyms. A completed attempt records practical evidence for the mapped skill.

---

## 12. Code Review

### `POST /api/code-reviews` → **201**

```json
{
  "title": "OrderService pricing logic",
  "language": "java",
  "code": "public class OrderService { … }",
  "context": "Optional: what the code should do and what to focus on."
}
```

`language` ∈ `java | python | javascript | cpp` (normalised server-side). Response `CodeReviewResponse`:

```json
{
  "id": 1,
  "title": "OrderService pricing logic",
  "language": "java",
  "sourceCode": "…",
  "correctnessScore": 80,
  "readabilityScore": 100,
  "namingScore": 100,
  "errorHandlingScore": 100,
  "structureScore": 100,
  "performanceScore": 100,
  "securityScore": 100,
  "overallScore": 94,
  "summary": "…",
  "findings": [{
    "source": "STATIC_ANALYSIS",
    "severity": "HIGH",
    "category": "Correctness",
    "line": 12,
    "message": "String comparison with == compares references, not values.",
    "suggestion": "Use \"SAVE10\".equals(coupon)."
  }],
  "strengths": ["…"],
  "recommendations": ["…"],
  "automatedTestStatus": "NOT_RUN",
  "automatedTestDetails": "No automated test suite was executed for this snippet.",
  "aiGenerated": false,
  "demo": true,
  "notice": "Static analysis only: no live AI provider is configured. Scores are deterministic rule-based deductions.",
  "createdAt": "2026-12-16T17:28:28Z"
}
```

`findings[].source` is `STATIC_ANALYSIS` or `AI`. `automatedTestStatus` is always `NOT_RUN` in this version — no test-pass claims are made. Each review records practical evidence for `Clean Code & Review`.

### `GET /api/code-reviews` → **200**

`CodeReviewSummary[]`: `{ id, title, language, overallScore, aiGenerated, demo, createdAt }`, newest first.

### `GET /api/code-reviews/{id}` → **200**

Returns the stored `CodeReviewResponse`; 404 for another student's review.

---

## 13. Industry Readiness & Progress Reports

### `GET /api/readiness` → **200**

```json
{
  "hasEvidence": true,
  "overall": 58.9,
  "level": "Developing",
  "dimensions": [{
    "key": "coding",
    "label": "Coding Ability",
    "weight": 0.25,
    "score": 60.7,
    "evidenceSummary": "Practical scores from 3 coding-related skills",
    "evidenceCount": 3
  }],
  "weights": {
    "coding": 0.25,
    "problemSolving": 0.20,
    "projectDevelopment": 0.20,
    "debugging": 0.10,
    "databaseApi": 0.10,
    "workflow": 0.10,
    "communication": 0.05
  },
  "strengths": ["Project Development (85.7/100)"],
  "weaknesses": ["Problem Solving (0/100)"],
  "recommendedActions": ["…"],
  "history": [{ "label": "December 2026 check-in", "score": 58.9, "at": "2026-12-16T17:26:00Z" }],
  "generatedAt": "2026-12-16T17:55:00Z"
}
```

Levels: `Not assessed`, `Beginner` (<30), `Emerging` (30–49), `Developing` (50–69), `Job Ready` (70–84), `Industry Ready` (≥85). Un-evidenced dimensions score 0 with `evidenceCount=0`.

### `GET /api/progress/reports` → **200**

`ProgressReportDto[]` newest first:

```json
[{
  "id": 3,
  "periodLabel": "Demo journey snapshot",
  "readinessScore": 58.9,
  "codingScore": 60.7,
  "problemSolvingScore": 0,
  "projectScore": 85.7,
  "debuggingScore": 81.3,
  "databaseApiScore": 68.6,
  "workflowScore": 85.7,
  "communicationScore": 86.4,
  "strengths": ["…"],
  "weaknesses": ["…"],
  "recommendedActions": ["…"],
  "skillSnapshot": { "Java Fundamentals": 71.3, "SQL Joins & Queries": 82.0 },
  "generatedAt": "2026-12-16T17:26:00Z"
}]
```

### `POST /api/progress/reports` → **201**

Body optional:

```json
{ "label": "December 2026 check-in" }
```

`label` max 120 chars; when blank a dated label is generated. Returns the stored `ProgressReportDto` snapshot of the current readiness.

---

## 14. Portfolio

### `GET /api/portfolio` → **200**

Creates the portfolio row on first access. `PortfolioResponse`:

```json
{
  "slug": "demo-student-2",
  "fullName": "Demo Student",
  "email": "demo.student@skillbridge.ai",
  "degree": "B.Tech",
  "college": "SkillBridge Institute of Technology (Demo Data)",
  "branch": "CSE",
  "semester": 7,
  "cgpa": 8.4,
  "careerGoal": "Java Full Stack Developer",
  "programmingLanguages": ["Java", "SQL", "JavaScript"],
  "technicalSkills": ["Java", "DSA", "SQL", "React"],
  "headline": "Java Full Stack Developer (in training)",
  "about": "…",
  "githubUsername": "demo-student",
  "linkedinUrl": "https://www.linkedin.com/in/demo-student",
  "publicVisible": true,
  "showEmail": false,
  "showProjects": true,
  "showScores": true,
  "demo": true,
  "readinessScore": 58.9,
  "verifiedCompetencies": [ /* SkillScoreDto[] */ ],
  "projects": [{
    "id": 4,
    "title": "Campus Recruitment Management System",
    "category": "SPRING_BOOT",
    "difficulty": "MEDIUM",
    "status": "EVALUATED",
    "progressPercent": 100,
    "githubUrl": "…",
    "deploymentUrl": "…",
    "evaluationScore": 100.0,
    "completed": true
  }],
  "achievements": [{ "title": "…", "description": "…", "date": "2026-12-16", "type": "ASSESSMENT" }],
  "assessments": [{
    "id": 1,
    "type": "DIAGNOSTIC",
    "theoryScore": 100.0,
    "practicalScore": 70.8,
    "gapScore": 29.2,
    "completedAt": "2026-12-16T17:26:00Z"
  }],
  "publicUrl": "/portfolio/demo-student-2",
  "updatedAt": "2026-12-16T17:26:00Z"
}
```

### `PUT /api/portfolio` → **200**

```json
{
  "headline": "Java Full Stack Developer (in training)",
  "about": "…",
  "githubUsername": "demo-student",
  "linkedinUrl": "https://www.linkedin.com/in/demo-student",
  "publicVisible": true,
  "showEmail": false,
  "showProjects": true,
  "showScores": true
}
```

`headline` is required (max 200). `linkedinUrl` must be empty or start with `http(s)://`. Returns the updated `PortfolioResponse`.

### `GET /api/portfolio/public/{slug}` → **200** (public, no auth)

Returns the public projection. **404** when the portfolio does not exist or `publicVisible=false`. When visible:

- `showEmail=false` → `email` is `null`
- `showProjects=false` → `projects=[]`
- `showScores=false` → `readinessScore=0`, `verifiedCompetencies=[]`, `assessments=[]`, achievements may still be shown by the UI only when scores are shown

The response includes `demo` so consumers can see that the portfolio belongs to a seeded demo account.

---

## 15. Admin — `/api/admin` (role `ADMIN` required)

### `GET /api/admin/stats` → **200**

```json
{
  "totalUsers": 2,
  "totalStudents": 1,
  "activeStudents": 1,
  "totalAssessments": 1,
  "completedAssessments": 1,
  "totalSubmissions": 1,
  "acceptedSubmissions": 0,
  "totalChallenges": 8,
  "totalProjectsGenerated": 1,
  "totalProjectsEvaluated": 1,
  "totalCodeReviews": 1,
  "totalSimulationsCompleted": 3,
  "totalMentorConversations": 2,
  "averageReadiness": 58.9,
  "commonGaps": [{
    "skill": "SQL Joins & Queries",
    "category": "SQL",
    "averageTheory": 100.0,
    "averagePractical": 82.0,
    "averageGap": 18.0,
    "studentsAffected": 1
  }],
  "students": [{
    "profileId": 2,
    "userId": 4,
    "fullName": "Demo Student",
    "email": "demo.student@skillbridge.ai",
    "degree": "B.Tech",
    "college": "…",
    "branch": "CSE",
    "semester": 7,
    "cgpa": 8.4,
    "careerGoal": "Java Full Stack Developer",
    "programmingLanguages": ["Java", "SQL"],
    "technicalSkills": ["Java", "DSA"],
    "enabled": true,
    "roles": ["STUDENT"],
    "demo": true,
    "assessed": true,
    "readinessScore": 58.9,
    "theoryAverage": 100.0,
    "practicalAverage": 70.8,
    "createdAt": "…"
  }],
  "demoDataPresent": true
}
```

`totalUsers` counts all users (including admins). `totalStudents` counts student profiles. Demo and unexecuted submissions are excluded from accepted/evidence averages.

### `PUT /api/admin/users/{userId}` → **200**

```json
{ "enabled": false, "roles": ["STUDENT"] }
```

Both fields are required in the request record. Returns the updated `StudentRow`. Guards (400):

- cannot disable your own account
- cannot remove your own ADMIN role
- cannot remove the last remaining admin

Role values are `STUDENT` and `ADMIN` (case-insensitive).

### `DELETE /api/admin/students/{profileId}` → **200**

```json
{ "message": "Student account deleted" }
```

Cascades assessments, results, evidence, roadmap, submissions, projects/milestones/submissions, simulations, reviews, conversations/messages, reports, portfolio, then the user. Blocked (400) for admin accounts, demo accounts and your own profile.

### `GET /api/admin/challenges` → **200**

Returns `ChallengeRow[]` including hidden test cases:

```json
[{
  "id": 1,
  "title": "Two Sum",
  "slug": "two-sum",
  "description": "…",
  "category": "DSA",
  "difficulty": "EASY",
  "primaryLanguage": "java",
  "points": 10,
  "skill": "Hashing & Collections",
  "inputFormat": "…",
  "outputFormat": "…",
  "starterCode": "…",
  "solutionHint": "…",
  "testCases": [{ "input": "…", "expectedOutput": "…", "hidden": false, "explanation": "…" }],
  "submissions": 1
}]
```

### `POST /api/admin/challenges` → **201** · `PUT /api/admin/challenges/{id}` → **200**

`ChallengeAdminRequest`:

```json
{
  "title": "Two Sum",
  "slug": "two-sum",
  "description": "…",
  "category": "DSA",
  "difficulty": "EASY",
  "primaryLanguage": "java",
  "starterCode": "…",
  "solutionHint": "…",
  "points": 10,
  "skill": "Hashing & Collections",
  "inputFormat": "…",
  "outputFormat": "…",
  "testCases": [
    { "input": "4\n2 7 11 15\n9\n", "expectedOutput": "0 1", "hidden": false, "explanation": "2 + 7 = 9" }
  ]
}
```

`title`, `description` and every test case's `expectedOutput` are required. `skill` must match a catalogue skill name to link evidence. On update, test cases are replaced. Create returns 201; update returns 200; both return `ChallengeRow`.

### `DELETE /api/admin/challenges/{id}` → **200**

```json
{ "message": "Challenge deleted" }
```

Blocked with 400 when the challenge has submissions.

### `GET /api/admin/content` → **200**

Curated learning content per skill:

```json
[{
  "skillId": 18,
  "skill": "Java Fundamentals",
  "category": "JAVA",
  "description": "…",
  "exercises": [{
    "title": "Build a CLI expense tracker",
    "description": "…",
    "type": "PROJECT",
    "hours": 4,
    "resourceUrl": "…"
  }],
  "challengeCount": 2
}]
```

### `GET /api/admin/settings/weights` → **200**

Returns the stored normalised fractions:

```json
{ "coding": 0.25, "problemSolving": 0.20, "projectDevelopment": 0.20, "debugging": 0.10, "databaseApi": 0.10, "workflow": 0.10, "communication": 0.05 }
```

### `PUT /api/admin/settings/weights` → **200**

```json
{
  "weights": {
    "coding": 30,
    "problemSolving": 20,
    "projectDevelopment": 20,
    "debugging": 10,
    "databaseApi": 10,
    "workflow": 5,
    "communication": 5
  }
}
```

All seven keys are required, each 0–100; unknown or missing keys → 400; total must be > 0. Values are normalised to fractions summing to 1.0 and returned.

---

## 16. HTTP Status Quick Reference

| Endpoint | Success |
| --- | --- |
| `POST /api/auth/register` | 201 |
| `POST /api/auth/login` | 200 |
| `POST /api/assessments/start` | 201 |
| `POST /api/assessments/{id}/submit` | 200 |
| `POST /api/mentor/conversations` | 201 |
| `POST /api/mentor/conversations/{id}/messages` | 200 |
| `DELETE /api/mentor/conversations/{id}` | 200 |
| `POST /api/projects/generate` | 201 |
| `POST /api/projects/{id}/start` | 200 |
| `PATCH /api/project-milestones/{id}` | 200 |
| `POST /api/projects/{id}/submit` | 200 |
| `POST /api/projects/{id}/submissions/{sid}/evaluate` | 200 |
| `POST /api/simulator/scenarios/{id}/start` | 201 |
| `POST /api/simulator/attempts/{id}/submit` | 200 |
| `POST /api/code-reviews` | 201 |
| `POST /api/progress/reports` | 201 |
| `PUT /api/portfolio` | 200 |
| `PUT /api/admin/users/{id}` | 200 |
| `DELETE /api/admin/students/{profileId}` | 200 |
| `POST /api/admin/challenges` | 201 |
| `PUT /api/admin/challenges/{id}` | 200 |
| `DELETE /api/admin/challenges/{id}` | 200 |
| `PUT /api/admin/settings/weights` | 200 |

---

## 17. Shared Data Types & Enums

### `SkillScoreDto`

```json
{
  "skillId": 18,
  "name": "Java Fundamentals",
  "category": "JAVA",
  "description": "…",
  "theoryScore": 100.0,
  "practicalScore": 71.3,
  "gap": 28.7,
  "theoryEvidence": 1,
  "practicalEvidence": 1,
  "status": "GAP"
}
```

`status` is one of `NOT_ASSESSED | STRONG | PROFICIENT | DEVELOPING | GAP | WEAK`. (The current status function returns all except `PROFICIENT`; see ARCHITECTURE §5.1 for exact rules.)

### Enum values

| Enum | Values |
| --- | --- |
| `AssessmentType` | `DIAGNOSTIC`, `FINAL` |
| `AssessmentStatus` | `IN_PROGRESS`, `COMPLETED` |
| `Difficulty` | `EASY`, `MEDIUM`, `HARD` |
| `MentorMode` | `EXPLAIN`, `DEBUG`, `HINTS`, `IMPROVE`, `CHAT` |
| `MessageRole` | `USER`, `ASSISTANT`, `SYSTEM` |
| `ActivityStatus` | `PENDING`, `IN_PROGRESS`, `COMPLETED` |
| `ActivityType` | `COURSE`, `PRACTICE`, `READING`, `PROJECT`, `SIMULATION` |
| `MilestoneStatus` | `PENDING`, `IN_PROGRESS`, `COMPLETED` |
| `ProjectCategory` | `JAVA`, `SPRING_BOOT`, `FULL_STACK`, `REACT`, `DATABASE`, `REST_API`, `AI_INTEGRATED` |
| `ProjectStatus` | `GENERATED`, `IN_PROGRESS`, `SUBMITTED`, `EVALUATED` |
| `SimulationType` | `GIT`, `DEBUGGING`, `TESTING`, `CODE_REVIEW`, `API`, `AGILE` |
| `SimulationStatus` | `AVAILABLE`, `IN_PROGRESS`, `COMPLETED` |
| `SubmissionStatus` | `QUEUED`, `PROCESSING`, `ACCEPTED`, `WRONG_ANSWER`, `COMPILATION_ERROR`, `RUNTIME_ERROR`, `TIME_LIMIT_EXCEEDED`, `DEMO_NOT_EXECUTED` |
| `SubmissionReviewStatus` | `SUBMITTED`, `REVIEWED` |
| `SkillCategory` | `JAVA`, `OOP`, `DSA`, `SQL`, `DATABASE`, `SPRING`, `REST_API`, `REACT`, `DEBUGGING`, `PROBLEM_SOLVING`, `SOFTWARE_FUNDAMENTALS`, `TESTING`, `WORKFLOW`, `COMMUNICATION` |
| `RoleName` | `STUDENT`, `ADMIN` |

### Ownership & visibility rules

- Every student-scoped endpoint resolves the caller through the JWT; resources belonging to another student return **404** (not 403) to avoid leaking existence.
- Public portfolio is the only unauthenticated way to read student data, and only when the student enabled it.
- Admin endpoints never return secrets; AI/Judge0 keys are only read by the backend.
