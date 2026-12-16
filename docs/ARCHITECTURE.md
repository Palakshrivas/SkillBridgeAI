# SkillBridge AI — Architecture

## 1. Purpose & Guiding Principles

SkillBridge AI turns academic knowledge into evidence of job-ready practice. It is built around three core innovations that share one evidence store:

1. **Skill Gap Analyzer** — compares theory scores with practical scores per skill using real assessment and activity evidence.
2. **AI Coding Mentor** — a guided coding assistant that receives the student's measured skill profile in its context.
3. **Real-World Project Engine** — generates industry-style projects, tracks milestones and evaluates submitted work against explicit criteria.

Design principles applied throughout the codebase:

| Principle | How it is enforced |
| --- | --- |
| **Evidence over claims** | Scores only change when a real activity is graded; un-evidenced skills and readiness dimensions are 0 / `NOT_ASSESSED`. |
| **Honest demo mode** | When AI or Judge0 is unconfigured, deterministic local engines respond and every affected artefact carries a `demo` / `aiGenerated` / `narrativeDemo` flag plus a visible UI label. Demo output is never presented as live AI. |
| **No arbitrary server-side execution** | User code is only sent to a Judge0 sandbox when configured. When Judge0 is absent it is inspected statically and marked `DEMO_NOT_EXECUTED`; no evidence is recorded. |
| **DTO-only API** | Controllers accept and return records from `com.skillbridge.dto`; JPA entities never cross the HTTP boundary. |
| **Defence in depth** | BCrypt, stateless JWT, role checks, disabled-account token rejection, Bean Validation, global exception handling, CORS allow-list, rate limiting. |
| **Secrets stay server-side** | AI and Judge0 credentials are read from environment variables by the backend only; the frontend calls `/api/platform/status` to learn whether they are live. |
| **Single source of truth for scores** | `SkillEvidenceService` owns the evidence store; `SkillGapService`, `ReadinessService`, `DashboardService` and the Admin statistics all read from it. |

---

## 2. High-Level Architecture

```
┌────────────────────────────────────────────────────────────────────────────┐
│                         Browser (React 19 + Vite)                          │
│  Tailwind UI · React Router 7 · Axios · Recharts · Lucide · Prism editor   │
│  AuthContext (JWT in localStorage) · ThemeContext · PlatformContext        │
└───────────────────────────────┬────────────────────────────────────────────┘
                                │  /api  (JSON, Bearer JWT)
                                ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                    Spring Boot 3.5 backend (Java 21, :8080)                │
│                                                                            │
│  Security filter chain ──► JwtAuthenticationFilter ──► Controllers         │
│  (CORS, stateless, role rules)     (rejects disabled/deleted users)        │
│                                                                            │
│  Controllers (15) ──► Services (21) ──► Spring Data JPA repositories      │
│        │                    │                                               │
│        │                    ├─► SkillEvidenceService  (single evidence store)
│        │                    ├─► ReadinessService (7 weighted dimensions)   │
│        │                    └─► RateLimitService (in-memory sliding window)│
│        │                                                                    │
│        ├─► AiService / OpenAiCompatibleAiClient (RestClient) ──► LLM API  │
│        │        └─ fallback: DemoMentorEngine / deterministic generators   │
│        └─► CodeExecutionService ──► Judge0Client (RestClient) ──► Judge0  │
│                 └─ fallback: StaticCodeAnalyzer only (no execution)        │
└───────────────────────────────┬────────────────────────────────────────────┘
                                │ JDBC (Hibernate, ddl-auto=update)
                                ▼
                     ┌────────────────────────────┐
                     │        MySQL 8             │
                     │  24 tables · utf8mb4       │
                     └────────────────────────────┘
```

---

## 3. Repository Layout

```
.
├── backend/                          Spring Boot 3.5.3 application
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/skillbridge/
│       │   ├── SkillBridgeApplication.java
│       │   ├── config/               AppProperties, OpenApiConfig, SeedDataService
│       │   ├── controller/           15 REST controllers
│       │   ├── dto/                  15 DTO holder classes (records)
│       │   ├── entity/               23 entities + BaseEntity
│       │   ├── exception/            ApiException, GlobalExceptionHandler
│       │   ├── integration/
│       │   │   ├── ai/               AiClient, OpenAiCompatibleAiClient, AiService, AiResult, AiChatMessage
│       │   │   └── codeexecution/    Judge0Client, Judge0ExecutionResult, Judge0Language
│       │   ├── repository/           Spring Data JPA repositories
│       │   ├── security/             SecurityConfig, JwtService, JwtAuthenticationFilter,
│       │   │                         CustomUserDetailsService, CurrentUserService
│       │   ├── service/impl/         21 services (see §4)
│       │   └── util/                 StaticCodeAnalyzer, ProjectBlueprints, AssessmentBank,
│       │                             LearningContentLibrary, SimulationTemplates, DemoMentorEngine, …
│       ├── main/resources/application.properties
│       └── test/                     JUnit 5 + MockMvc + H2 tests
├── frontend/                         Vite 6 + React 19 SPA
│   ├── package.json, vite.config.js, tailwind.config.js, postcss.config.js, index.html
│   ├── public/favicon.svg
│   └── src/
│       ├── main.jsx, App.jsx, index.css
│       ├── lib/                      api.js (Axios), format.js (labels/styles/formatters)
│       ├── context/                  AuthContext, ThemeContext, PlatformContext
│       ├── components/               Layout, ProtectedRoute, CodeEditor, ui.jsx
│       └── pages/                    17 pages + 4 auth pages
├── database/schema.sql               MySQL 8 DDL (structure only)
├── docs/                             API_DOCUMENTATION.md, ARCHITECTURE.md
├── PROJECT_PLAN.md, TASKS.md, README.md, .env.example, .gitignore
```

---

## 4. Backend Architecture

### 4.1 Layering

```
HTTP → SecurityFilterChain → Controller (@Valid DTO) → Service (@Transactional) → Repository → MySQL
                                   ▲                          │
                                   └── GlobalExceptionHandler ◄┘ (ApiException → JSON envelope)
```

- **Controllers** are thin: mapping, validation, HTTP status selection, current-user resolution.
- **Services** own business rules, transactions and authorisation checks on owned resources (`getMine`, ownership comparisons).
- **Repositories** are Spring Data JPA interfaces; some use `@EntityGraph` to avoid lazy-loading problems with `open-in-view=false` (e.g. `StudentProfileRepository.findByUserId`).
- **DTOs** are Java records grouped in holder classes (`AuthDtos`, `AssessmentDtos`, …).
- **CurrentUserService** resolves the authenticated `User` and `StudentProfile` from the `SecurityContext`; student-only endpoints fail with 403/404 semantics if no profile exists.

### 4.2 Services (`service/impl`)

| Service | Responsibility |
| --- | --- |
| `ActivityTracker` | Updates `lastActiveAt` / learning streak on learner activity |
| `AdminService` | Platform stats, gap analytics, user enable/role management, cascade student deletion, challenge CRUD, content overview, weight validation |
| `AssessmentBank` | Deterministic diagnostic/final question papers (theory MCQs + practical tasks with rubrics) |
| `AssessmentService` | Start/resume, save drafts, deterministic grading, evidence recording, roadmap regeneration, stored result |
| `AuthService` | Register, login, forgot/reset password (in-memory tokens), current user |
| `CodeExecutionService` | Judge0 run/submit dispatch and demo fallback (`DEMO_NOT_EXECUTED`) |
| `CodeReviewService` | Static analysis + optional live AI merge, persistence, evidence recording |
| `CodingLabService` | Challenge listing/detail, run, submit against test cases, submission history |
| `DashboardService` | Aggregates stored data into the dashboard payload |
| `DemoMentorEngine` | Deterministic mentor replies per mode using code, topic and skill profile |
| `MentorService` | Conversations, messages, profile-aware system prompt, AI call with demo fallback |
| `PlatformService` | Builds the public platform status (never exposes secrets) |
| `PortfolioService` | Private portfolio build/update, public projection with visibility toggles |
| `ProfileService` | Profile read/update, onboarding state, password change |
| `ProjectService` | Project generation (blueprint or live AI), lifecycle, milestones, submissions, honest evaluation, readiness snapshot |
| `RateLimitService` | In-memory sliding-window limiter for auth, AI, code run/submit |
| `ReadinessService` | 7-dimension readiness, levels, weight storage/validation, progress report snapshots/history |
| `RoadmapService` | Week-by-week roadmap generation from weakest skills, activity completion |
| `SimulationService` | Scenario overview, attempt start, deterministic rubric coverage grading, evidence |
| `SkillEvidenceService` | Single evidence store: skill catalogue, incremental theory/practical averages, gap and status |
| `SkillGapService` | Gap report, priorities, recommendations, narrative (live or demo) |

### 4.3 Security

`SecurityConfig` builds a stateless filter chain:

| Rule | Policy |
| --- | --- |
| `OPTIONS /**` | permit all (CORS preflight) |
| `/api/auth/register`, `/login`, `/forgot-password`, `/reset-password` | public |
| `/api/health`, `/api/platform/status`, `/api/portfolio/public/**`, swagger paths, `/actuator/health` | public |
| `/api/admin/**` | `hasRole("ADMIN")` |
| everything else | authenticated |

- **JWT**: `JwtService` signs HS256 tokens with `JWT_SECRET`; subject is the user's email; expiry from `JWT_EXPIRATION_MS` (default 24 h). A `401` JSON body `{status:401,message:"Authentication required"}` is written by the entry point when credentials are missing/invalid.
- **`JwtAuthenticationFilter`**: loads the user through `CustomUserDetailsService`. If the account is disabled, it responds `401` with `This account has been disabled. Contact an administrator.`; if the user was deleted, it catches `UsernameNotFoundException` and responds `401` `Invalid or expired token`. This means an existing token stops working the moment an admin disables or deletes the account.
- **Login** on a disabled account returns `403` (`DisabledException` handled by `GlobalExceptionHandler`); bad credentials return `401`.
- **Password hashing**: `BCryptPasswordEncoder(10)`.
- **CORS**: origins from `CORS_ALLOWED_ORIGINS` (default `http://localhost:5173,http://localhost:4173,http://localhost:3000`), methods `GET,POST,PUT,PATCH,DELETE,OPTIONS`, allowed headers `Authorization, Content-Type, Accept, X-Requested-With`, credentials allowed.
- **Rate limiting** (`RateLimitService`, sliding window, per key in memory):

  | Key | Limit |
  | --- | --- |
  | `auth:login:{email}` | 10 / 60 s |
  | `auth:register:{email}` | 10 / 60 s |
  | `auth:forgot:{email}` | 5 / 300 s |
  | `ai:mentor:{email}` | 20 / 60 s (create + send) |
  | `code:run:{email}` | 30 / 60 s |
  | `code:submit:{email}` | 20 / 60 s |
  | `ai:project:{email}` | 10 / 60 s |
  | `ai:review:{email}` | 15 / 60 s |

  Exceeding a limit throws `ApiException.tooManyRequests` → HTTP 429 with a retry hint.

- **Admin safety guards**: an admin cannot disable or demote themselves, the last admin cannot be demoted, and admins/demo accounts/self cannot be deleted through the student-delete endpoint. Deleting a student cascades through every dependent table in FK order inside one transaction.

### 4.4 Error Handling

`GlobalExceptionHandler` converts exceptions into a consistent JSON envelope:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/auth/register",
  "timestamp": "2026-12-16T17:00:00Z",
  "fieldErrors": { "email": "Enter a valid email address" }
}
```

Mappings: `ApiException` → its status; validation → 400 with `fieldErrors`; `BadCredentialsException` → 401; `DisabledException` → 403; `AccessDeniedException` → 403; malformed JSON → 400; `NoResourceFoundException` → 404; method not supported → 405; anything else → 500 `Unexpected server error` (details logged server-side only).

### 4.5 AI Integration

- **Abstraction**: `AiClient` (`isConfigured`, `modelName`, `providerName`, `complete(systemPrompt, messages, temperature, maxTokens)`).
- **Implementation**: `OpenAiCompatibleAiClient` uses Spring `RestClient` against `{AI_BASE_URL}/chat/completions` with `Authorization: Bearer {AI_API_KEY}` and configurable timeouts (`AI_TIMEOUT_SECONDS`). This works with OpenAI, Groq, Together, OpenRouter, Ollama's `/v1` endpoint, and compatible gateways.
- **`AiService`** wraps the client: `isLive()` is true only when a non-blank key is configured; `complete(...)` returns `AiResult(content, live, notice)`. On a live failure it logs and falls back to deterministic output with `live=false`.
- **Where AI is used** (all optional — each has a deterministic fallback):
  - Mentor replies (live system prompt includes skill profile, gaps, career goal, code context)
  - Assessment/Skill Gap narrative
  - Project generation (blueprints are the fallback) and evaluation narrative (score is always deterministic)
  - Code review narrative, recommendations and extra findings (tagged `AI`; static findings tagged `STATIC_ANALYSIS`)
- **Demo notice** constant: `DEMO MODE - generated locally by SkillBridge's deterministic demo engine, not by a live LLM.`
- If a live AI call returns unusable JSON in the code-review/project paths, the code falls back safely to deterministic output.

### 4.6 Judge0 Integration

- `Judge0Client` posts to `{JUDGE0_BASE_URL}/submissions?base64_encoded=false&wait=true` with `X-Auth-Token` when self-hosted, or `X-RapidAPI-Key` / `X-RapidAPI-Host` when `JUDGE0_API_HOST` is set (RapidAPI mode).
- Language IDs: Java 62, Python 71, C++ 54, JavaScript 63 (`Judge0Language`).
- `CodeExecutionService` normalises statuses (`Accepted`, `Wrong Answer`, `Compilation Error`, `Runtime Error (NZEC)`, `Time Limit Exceeded`, …).
- **If `JUDGE0_BASE_URL` is blank**: `isConfigured()` is false. Run/submit return `status=DEMO_NOT_EXECUTED`, `demo=true`, a message explaining Judge0 is not configured, and static hints; submissions are persisted with `demo=true` and **no skill evidence is recorded**. The UI repeats this in a warning banner.
- The application server never compiles or executes user code itself.

### 4.7 Configuration (`AppProperties`)

All settings bind from `application.properties` with environment overrides:

| Property | Env var | Default |
| --- | --- | --- |
| `spring.datasource.url` | `DB_HOST`, `DB_PORT`, `DB_NAME` | `localhost:3306/skillbridge` |
| `spring.datasource.username/password` | `DB_USER`, `DB_PASSWORD` | `skillbridge` / dev default |
| `skillbridge.jwt.secret` | `JWT_SECRET` | dev-only default |
| `skillbridge.jwt.expiration-ms` | `JWT_EXPIRATION_MS` | `86400000` |
| `server.port` | `SERVER_PORT` | `8080` |
| `skillbridge.cors.allowed-origins` | `CORS_ALLOWED_ORIGINS` | 5173, 4173, 3000 |
| `skillbridge.ai.*` | `AI_PROVIDER`, `AI_BASE_URL`, `AI_MODEL`, `AI_API_KEY`, `AI_TIMEOUT_SECONDS` | `openai`, OpenAI URL, `gpt-4o-mini`, blank, 60 |
| `skillbridge.judge0.*` | `JUDGE0_BASE_URL`, `JUDGE0_API_KEY`, `JUDGE0_API_HOST`, `JUDGE0_TIMEOUT_SECONDS` | blank, blank, blank, 20 |
| `skillbridge.seed.demo-data` | `SEED_DEMO_DATA` | `true` |

---

## 5. Evidence & Scoring Model

### 5.1 Skill evidence (17 skills)

`StudentSkill` stores per student and skill: `theoryScore`, `theoryEvidenceCount`, `practicalScore`, `practicalEvidenceCount`, `lastUpdatedAt`. New evidence is integrated as an incremental average:

```
newCount = oldCount + 1
newScore = (oldScore * oldCount + score) / newCount
gap      = max(0, theoryScore − practicalScore)
```

Skill status (from `SkillDtos.SkillScoreDto`):

Status is computed in this order (first match wins):

| Status | Condition |
| --- | --- |
| `NOT_ASSESSED` | theory and practical evidence counts are both 0 |
| `GAP` | theory evidence exists, theory ≥ 55 and `gap ≥ 20` |
| `STRONG` | practical evidence exists, practical ≥ 70 and `gap < 15` |
| `WEAK` | practical evidence exists and practical < 40 |
| `DEVELOPING` | any other skill with evidence |

(`PROFICIENT` is reserved in the DTO contract but the current status function never returns it.)

**Sources of evidence**

| Source | Records | Kind |
| --- | --- | --- |
| Assessment theory MCQs | correct answer → score per linked skill | theory |
| Assessment practical tasks | rubric keyword coverage → per linked skill | practical |
| Coding submission | only when Judge0 actually executed the code (not demo, not `DEMO_NOT_EXECUTED`): score = passed tests / total tests × 100 | practical |
| Code review | rule-based overall score → `Clean Code & Review` | practical |
| Industry simulation | rubric coverage score → mapped skill | practical |
| Project evaluation | evaluation score → mapped project skills | practical |
| Mentor | no score evidence | — |

Completing roadmap activities does **not** change skill scores (it only affects roadmap progress and the project-milestone signal).

### 5.2 Skill Gap report

`SkillGapService.analyze(student)` reads evidence and produces: overall theory/practical (averages over evidenced skills), `theoryToPracticeGap`, strongest/weakest skills, missing industry skills (catalogue skills with no evidence, prioritised by the student's career goal), recommended exercises from `LearningContentLibrary`, recommended project categories, ordered priorities and a narrative. The narrative is AI-generated only when live (`narrativeDemo=false`); otherwise deterministic (`narrativeDemo=true`).

### 5.3 Industry Readiness (7 dimensions)

`ReadinessService.compute(student)` derives each dimension from stored evidence only:

| Key | Dimension | Default weight | How the score is computed |
| --- | --- | --- | --- |
| `coding` | Coding Ability | 0.25 | If coding-related skills (categories `JAVA`, `OOP`, `DSA`) have evidence and real (non-demo) submissions exist: 60% skill practical average + 40% submission acceptance rate. If only submissions exist: acceptance rate. If only skills exist: skill practical average. Otherwise 0. |
| `problemSolving` | Problem Solving | 0.20 | Practical skill average over skills named `Problem Solving` or in category `DSA`. |
| `projectDevelopment` | Project Development | 0.20 | Average over non-template projects of `0.5 × milestone progress + 0.5 × latest evaluation score` (evaluation counts as 0 when not yet evaluated). |
| `debugging` | Debugging | 0.10 | Practical score of the `Debugging` skill. |
| `databaseApi` | Database & API Skills | 0.10 | Practical skill average of `SQL Joins & Queries`, `Database Design`, `REST API Design`. |
| `workflow` | Development Workflow | 0.10 | Practical skill average of `Git & GitHub Workflow`, `Testing & Code Quality`. |
| `communication` | Communication & Collaboration | 0.05 | Practical skill average of `Clean Code & Review`, `Agile & Collaboration`. |

```
overall = Σ (dimension.score × dimension.weight / Σ weights)
```

Un-evidenced dimensions contribute 0 and report `evidenceCount=0`. If no dimension has evidence at all, `hasEvidence=false` and the level is `Not assessed`. Otherwise overall is rounded and mapped to a level: `Beginner` (<30), `Emerging` (30–49), `Developing` (50–69), `Job Ready` (70–84), `Industry Ready` (≥85). Strengths list evidenced dimensions ≥65; weaknesses list evidenced dimensions <50.

Weights are persisted in `platform_settings` (`setting_key = 'readiness.weights'`, JSON map). The admin endpoint requires all 7 keys, each value 0–100, rejects unknown keys or missing keys with 400, and stores normalised fractions rounded so they sum to 1.0.

`ProgressReport` snapshots store the period label, overall readiness, all seven dimension scores, strengths, weaknesses, recommended actions and a skill snapshot map.

---

## 6. Module Flows

### 6.1 Assessment & Skill Gap (Core Innovation 1)

1. `POST /api/assessments/start?type=DIAGNOSTIC` — returns an existing in-progress paper or builds a new one from `AssessmentBank` (theory MCQs + practical prompts with rubrics). HTTP 201.
2. Student answers in the UI; `POST /api/assessments/{id}/submit` sends `{answers:{questionId: "answer"}}`.
3. `AssessmentService` grades theory by option index and practical answers by rubric keyword coverage (`|` separates synonyms). Each question contributes evidence to its linked skill.
4. On completion: assessment scores are stored, roadmap is regenerated from the updated gaps, and the result narrative is built (live AI if configured, otherwise deterministic).
5. `GET /api/assessments/{id}/result` and `GET /api/skill-gap` return the stored result and the live gap report.

### 6.2 AI Coding Mentor (Core Innovation 2)

- `MentorService` builds a system prompt describing the mode (`EXPLAIN`, `DEBUG`, `HINTS`, `IMPROVE`, `CHAT`), the student's strongest/weakest skills, gap and career goal, plus any attached code.
- Live mode calls `AiService.complete`; demo mode calls `DemoMentorEngine`, which produces mode-appropriate structured guidance from the code/topic (e.g. identifies patterns in attached code, gives Socratic hints, checklists), a demo notice and suggested follow-ups.
- Messages are persisted in `ai_messages` with the `demo` flag, and the conversation `demo` flag reflects whether any demo reply was produced.

### 6.3 Real-World Project Engine (Core Innovation 3)

1. `POST /api/projects/generate` — when AI is live, the LLM is asked for a structured project; if AI is off or the response is unusable, a blueprint is chosen from `ProjectBlueprints` based on category/difficulty/interests/custom idea. The generated project, milestones, requirements and tech stack are persisted; `demo` reflects the fallback path.
2. `POST /api/projects/{id}/start` → `IN_PROGRESS`.
3. `PATCH /api/project-milestones/{milestoneId}` updates milestone status and recomputes project progress.
4. `POST /api/projects/{id}/submissions` records GitHub/docs/deployment links and notes, sets `SUBMITTED`.
5. `POST /api/projects/{id}/submissions/{submissionId}/evaluate` computes a deterministic score:

   ```
   score = 0.45 × milestone progress
         + 0.15 × artefact completeness (github, docs, deployment)
         + 0.20 × functional-requirement keyword coverage in notes
         + 0.20 × documentation/notes quality
   ```

   Requirement coverage entries are marked `MET`, `PARTIAL` or `MISSING` with the evidence text. The evaluation response and feedback **explicitly state that the GitHub repository was not fetched**. Live AI may supply narrative feedback only. The project becomes `EVALUATED`, practical evidence is recorded for the mapped skills, and a readiness snapshot report is generated.

### 6.4 Coding Lab

- Challenge list + detail (hidden tests excluded from detail; `hiddenTestCount` exposed).
- `POST /api/challenges/{id}/run` and `/api/code/run` run custom input via `CodeExecutionService`; `POST /api/challenges/{id}/submit` runs all test cases and compares trimmed stdout with expected output.
- When Judge0 is configured, a genuinely executed submission records practical evidence for the challenge's skill equal to `passedTests / totalTests × 100`. When unconfigured, nothing is executed and no evidence is recorded.
- Every submission stores language, status, passed/total tests, timing, output, failure message, source code and `demo` flag.

### 6.5 Industry Simulator

- Templates are stored as `IndustrySimulation` rows with `template=true`. `GET /api/simulator` returns available templates and the student's attempts.
- Starting a template clones it into an attempt (`template=false`) without exposing rubric key points.
- Submission is graded by `SimulationService`: token matching of key points per step (synonyms split on `|`), coverage per step, weighted score 0–100, pass ≥ 60, feedback and improvements. Completed attempts record practical evidence for the mapped skill.

### 6.6 Code Review

- `StaticCodeAnalyzer` inspects source text (language-aware regex/brace checks) and produces findings (severity, category, line, message, suggestion) plus seven dimension scores.
- If AI is live, the service requests JSON analysis and merges AI findings tagged `source=AI`; otherwise all findings are `STATIC_ANALYSIS`.
- `automatedTestStatus` is always `NOT_RUN` with an honest explanation; `demo` and `aiGenerated` are reported separately.
- Practical evidence for `Clean Code & Review` is recorded from the overall score.

### 6.7 Portfolio

- `GET /api/portfolio` builds the private view from profile, evidence, projects, assessments and achievements; creates the portfolio row if missing.
- `PUT /api/portfolio` validates headline, links, toggles.
- `GET /api/portfolio/public/{slug}` is public: returns 404 when the portfolio is private/missing; otherwise removes email when `showEmail=false`, projects when `showProjects=false`, and scores/competencies/assessments when `showScores=false`.

### 6.8 Dashboard & Admin

- `DashboardService` aggregates only stored rows: skill overview, gap, coding stats, streak, roadmap progress, project progress, next roadmap activity, recent feedback (latest code reviews, project evaluations, assessment results, mentor demo notices), progress history, readiness and core module counters. Demo/unexecuted submissions are excluded from `codingSolved`.
- `AdminService.stats` computes counters, average readiness across assessed non-demo evidence, and common gaps from `StudentSkill` evidence; `students` rows include roles, enabled flag, demo flag, assessed flag, readiness and theory/practical averages.

---

## 7. Frontend Architecture

### 7.1 Stack & Build

- **React 19**, **Vite 6**, JavaScript (JSX), **Tailwind CSS 3.4** with `darkMode: 'class'`, custom `brand` palette, card/button/input component classes in `index.css`.
- **React Router DOM 7** (v6-style `<Routes>` API), **Axios** instance (`baseURL: '/api'`), **Recharts 3** charts, **Lucide React** icons, **react-simple-code-editor + PrismJS** (Java, C, C++, JavaScript, Python grammars imported in dependency order).
- Dev proxy `/api` → `http://localhost:8080`; production build uses `manualChunks` to split `vendor` (React/Router/Axios), `charts` (Recharts/D3), `code-editor` (Prism/editor) and `icons`.
- Fonts are system/UI stack plus JetBrains Mono fallback for code; no external CDN dependencies are required at runtime.

### 7.2 Contexts & libs

| Module | Role |
| --- | --- |
| `lib/api.js` | Axios instance; attaches Bearer token from `localStorage['skillbridge.token']`; clears it and triggers the unauthorized handler on 401; `errorMessage(err, fallback)` extracts the backend envelope message / `fieldErrors`. |
| `lib/format.js` | Date/time helpers (`formatDate`, `formatDateTime`, `relativeTime`), `titleCase`, score colours, status styles, labels for categories, simulation types, mentor modes. |
| `context/AuthContext.jsx` | Holds token + user, `login`, `register`, `logout`, `refreshUser` (via `/auth/me`), restores session on load. |
| `context/ThemeContext.jsx` | Light (default) / dark theme with `document.documentElement.classList` and `localStorage`. |
| `context/PlatformContext.jsx` | Fetches `/platform/status` once for `aiLive`, `judge0Configured`, version info. |
| `components/ui.jsx` | Shared primitives: `Spinner`, `PageLoader`, `PageHeader`, `Badge`, `StatCard`, `ProgressBar`, `ScoreRing`, `EmptyState`, `Alert`, `Modal`, `Tabs`, `Toggle`, `DemoBadge`, `RichText` (safe lightweight Markdown renderer that builds React elements, no raw HTML injection), `KeyValue`, `ScorePill`, `StatusChip`. |
| `components/CodeEditor.jsx` | Prism-highlighted editable editor + read-only `CodeBlock`. |
| `components/Layout.jsx` | Responsive sidebar + topbar. Students see Dashboard, Skill Assessment, Skill Gap Analyzer, Learning Roadmap, Coding Lab, AI Coding Mentor, Project Engine, Industry Simulator, Code Review, My Portfolio, Progress Reports, Settings. Admins see Admin Dashboard + Settings with a note. |
| `components/ProtectedRoute.jsx` | Authentication wrapper (`ProtectedRoute`) and helpers for onboarding / admin requirements. |

### 7.3 Routing (`src/App.jsx`)

| Path | Access | Page |
| --- | --- | --- |
| `/login`, `/register`, `/forgot-password` | public (redirects signed-in users) | auth pages |
| `/reset-password` | public | reset form |
| `/portfolio/:slug` | public | `PublicPortfolioPage` (no app layout) |
| `/onboarding` | authenticated student, incomplete onboarding | `OnboardingPage` |
| `/` | student, onboarded | `DashboardPage` |
| `/assessment` | student | `SkillAssessmentPage` |
| `/skill-gap` | student | `SkillGapPage` |
| `/roadmap` | student | `RoadmapPage` |
| `/coding-lab` | student | `CodingLabPage` |
| `/mentor` | student | `MentorPage` |
| `/project-engine` | student | `ProjectEnginePage` |
| `/simulator` | student | `SimulatorPage` |
| `/code-review` | student | `CodeReviewPage` |
| `/portfolio` | student | `PortfolioPage` |
| `/reports` | student | `ReportsPage` |
| `/settings` | any authenticated user | `SettingsPage` |
| `/admin` | admin only | `AdminPage` |
| `*` | public | 404 page |

Admins are redirected from student routes to `/admin`; students attempting `/admin` are redirected to `/`; the API additionally enforces role access (403).

### 7.4 UX details

- Light theme default with a dark-mode toggle in the topbar and Settings.
- Demo badges appear in the topbar ("Demo AI" when AI is unconfigured, "Demo data" for demo accounts), on demo artefacts, and in explanatory alert banners on Mentor, Coding Lab, Code Review, Project Engine pages.
- Charts: dashboard (bar/radar/area/coding activity), skill gap (horizontal bars), reports (radar/area), admin (common gaps bar chart).
- All forms show inline validation and backend error messages; loading/empty/error states exist for every data view.

---

## 8. Data Model

24 tables in MySQL 8 (`utf8mb4`), defined in `database/schema.sql`; Hibernate manages the live schema with `ddl-auto=update`.

| Group | Tables |
| --- | --- |
| Identity | `users`, `roles`, `user_roles`, `student_profiles` |
| Skills & evidence | `skills`, `student_skills` |
| Assessment | `assessments`, `assessment_questions`, `assessment_results` |
| Coding Lab | `coding_challenges`, `coding_test_cases`, `coding_submissions` |
| Roadmap | `learning_roadmaps`, `learning_activities` |
| Mentor | `ai_conversations`, `ai_messages` |
| Projects | `projects`, `project_milestones`, `project_submissions` |
| Review & simulation | `code_reviews`, `industry_simulations` |
| Career | `progress_reports`, `portfolio_profiles` |
| Platform | `platform_settings` |

Key relationships:

- `users` 1:1 `student_profiles`; `users` N:M `roles` via `user_roles`
- `student_profiles` 1:N `student_skills` N:1 `skills` (unique per student+skill)
- `assessments` 1:N `assessment_questions`; 1:1 `assessment_results`
- `coding_challenges` 1:N `coding_test_cases`; `student_profiles` 1:N `coding_submissions` (N:1 challenge)
- `learning_roadmaps` 1:N `learning_activities`
- `ai_conversations` 1:N `ai_messages`
- `projects` 1:N `project_milestones`, 1:N `project_submissions`
- `student_profiles` 1:1 `portfolio_profiles` (unique slug), 1:N `code_reviews`, `industry_simulations` (templates have no student profile), `progress_reports`

Enums stored as strings: assessment type/status/question type, difficulty, milestone/project/submission statuses, activity type/status, conversation mode, simulation type, mentor roles, readiness levels computed at runtime.

---

## 9. Seeding & Demo Mode

`SeedDataService` (an `ApplicationRunner`) runs on startup:

1. Always (when missing): roles, 17 skills, readiness weights setting, 8 coding challenges with test cases, 6 simulation templates, 7 project blueprints as templates — only when the relevant table is empty.
2. Only when `userRepository.count() == 0` and `SEED_DEMO_DATA=true`: admin account, demo student account, and a complete demo journey (diagnostic assessment, skill evidence, roadmap, evaluated project, code review, simulations, mentor conversations, one `DEMO_NOT_EXECUTED` submission, reports, portfolio). The demo journey is produced by deterministic demo engines, labelled as demo, and never claims live AI execution.

Demo credentials:

| Role | Email | Password |
| --- | --- | --- |
| Student | `demo.student@skillbridge.ai` | `Demo@1234` |
| Admin | `admin@skillbridge.ai` | `Admin@1234` |

---

## 10. Testing Strategy

| Layer | Tool | What is covered |
| --- | --- | --- |
| Unit | JUnit 5 | `StaticCodeAnalyzer` rules, rubric keyword grading with synonyms, readiness level gates, default weights |
| Integration | `@SpringBootTest` + `MockMvc` + H2 (MySQL mode) | 401 for anonymous, platform status demo reporting, complete student journey through every module with evidence assertions, admin catalogue/role/disable protections |
| API script | PowerShell against live MySQL + jar | Full endpoint sweep with HTTP status assertions, demo account verification |
| Frontend | `vite build` + browser smoke test | Compilation, chunking, login, all routes, Code Review submit flow, public portfolio, admin dashboard, zero console errors |

Test profile (`src/test/resources/application-test.properties`) uses H2, disables demo seeding, and leaves AI/Judge0 unconfigured to exercise demo paths deterministically.

---

## 11. Deployment & Operational Notes

- **Backend**: `mvn -q -DskipTests package` then `java -jar target/skillbridge-backend-1.0.0.jar`; configure via environment variables. Java 21+ runtime is required.
- **Frontend**: `npm ci` (use `--ignore-scripts` if npm postinstall scripts are blocked in your environment), `npm run build` produces `frontend/dist`; serve with any static host and proxy `/api` to the backend, or use `npm run dev` (port 5173) / `npm run preview` (port 4173) for local use. Both dev and preview servers proxy `/api` to `VITE_PROXY_TARGET` (default `http://localhost:8080`).
- **MySQL**: create database/user, import `database/schema.sql` or let Hibernate create tables; the default datasource URL includes `createDatabaseIfNotExist=true`.
- **Scale-out**: rate-limit buckets and password-reset tokens are in-memory and per instance; use a shared store (e.g. Redis) if running multiple backend replicas. Progress reports are stored snapshots; readiness is computed on demand.
- **Observability**: Actuator health endpoint is exposed; application logs go to stdout (`logging.level.com.skillbridge=INFO`).
- **No Docker** was available in the build environment; the architecture uses only external HTTP integrations (AI provider, Judge0) so it containerises cleanly later.

---

## 12. Deliberate Limitations

1. No code is executed without Judge0; static analysis never claims runtime correctness.
2. GitHub repositories are not fetched; project evaluation is explicit about this.
3. AI output is optional and always labelled; demo engines are deterministic and rule-based, not language models.
4. Forgot-password returns a development reset token because no email provider is configured.
5. Roadmap activity completion is progress tracking, not skill evidence.
6. Frontend bundle is chunk-split but Recharts remains the largest chunk (~510 kB raw / ~144 kB gzip); route-level lazy loading would be the next optimisation if needed.
