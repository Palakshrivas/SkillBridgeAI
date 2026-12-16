# SkillBridge AI — Tasks & Verification Status

Legend: `[x]` implemented **and** verified · `[~]` implemented and integration-ready, but not verified against a live external service in this environment · `[ ]` not started.

Last verification run: 2026-12-16 (Windows, JDK 24 runtime compiling with `--release 21`, Maven 3.9.16, Node 26.13.1, MySQL 8.0.43 on port 3307).

---

## 1. Foundation & Infrastructure

- [x] Monorepo layout at workspace root: `frontend/`, `backend/`, `database/schema.sql`, `docs/`, `README.md`, `.env.example`
- [x] Spring Boot 3.5.3 backend with Java 21 language level (`maven-compiler-plugin` `<release>21</release>`)
- [x] Dependencies pinned: Spring Web, Spring Data JPA, Hibernate, Spring Security, Bean Validation, Actuator, MySQL Connector/J, Lombok 1.18.42, jjwt 0.12.6, springdoc-openapi 2.8.9
- [x] MySQL 8 database `skillbridge` provisioned (dev instance on port 3307) and connected
- [x] `application.properties` driven entirely by environment variables with safe local defaults
- [x] `.env.example` documents every variable
- [x] `database/schema.sql` reference DDL generated from the live schema (24 tables, 27 foreign keys) and re-import validated
- [x] Spring profile `application-test.properties` (H2 in MySQL mode) for self-contained tests
- [x] Vite 6 + React 19 + Tailwind CSS 3.4 + React Router DOM 7 + Axios + Lucide React + Recharts 3 + PrismJS editor
- [x] Vite dev proxy `/api` → `http://localhost:8080`; production build passes with manual vendor chunks
- [x] `.gitignore` covers build output, dependencies, env files and logs

## 2. Backend — Domain, Security, API Conventions

- [x] 23 JPA entities (plus `BaseEntity`), 24 tables including `user_roles`
- [x] DTO-only controllers — JPA entities are never serialised
- [x] Global `@RestControllerAdvice` error envelope `{status, error, message, path, timestamp, fieldErrors?}`
- [x] BCrypt (strength 10) password hashing, stateless JWT (HS256)
- [x] Roles `STUDENT` and `ADMIN`; `/api/admin/**` requires `ADMIN` (student receives 403, anonymous receives 401)
- [x] Disabled accounts: login returns 403 and existing JWTs are rejected with 401 by `JwtAuthenticationFilter`
- [x] Deleted accounts: token resolves to 401 `Invalid or expired token`
- [x] Bean Validation on all request DTOs
- [x] CORS restricted to `CORS_ALLOWED_ORIGINS` (defaults: 5173, 4173, 3000)
- [x] In-memory token-bucket rate limiting:
  - login 10/min per email, register 10/min per email, forgot-password 5 per 5 min per email
  - mentor messages/create 20/min per user, code run 30/min, code submit 20/min, project generate 10/min, code review 15/min
- [x] OpenAPI/Swagger UI at `/swagger-ui.html`, JSON at `/v3/api-docs`
- [x] Public endpoints: health, platform status, auth register/login/forgot/reset, public portfolio, OpenAPI
- [x] Wrong HTTP method → 405; unknown path → 404

## 3. Core Innovation 1 — Skill Assessment & Skill Gap Analyzer

- [x] Diagnostic and final assessment papers built from a real question bank (theory MCQs + practical rubric questions)
- [x] `POST /api/assessments/start?type=DIAGNOSTIC|FINAL` resumes an in-progress paper or creates one (201)
- [x] Resume-safe answer persistence and deterministic grading on submit
- [x] Practical answers graded by rubric keyword coverage (synonyms supported); theory by option index
- [x] Evidence-based incremental skill scoring (theory average, practical average, evidence counts per skill)
- [x] `gap = max(0, theory − practical)` per skill; statuses `NOT_ASSESSED | STRONG | PROFICIENT | DEVELOPING | GAP | WEAK`
- [x] Skill Gap report: overall theory/practical, gap, strongest, weakest, missing industry skills, recommended exercises, recommended projects, priorities, narrative
- [x] 17-skill catalogue seeded from `SkillEvidenceService.defaultCatalogue()`
- [x] LLM narrative only when a live AI provider is configured; otherwise deterministic demo narrative flagged `narrativeDemo=true`
- [x] Skill Gap Analyzer page with charts, priorities, evidence table and roadmap regeneration

## 4. Core Innovation 2 — AI Coding Mentor

- [x] Conversation persistence (`ai_conversations`, `ai_messages`) scoped to the student
- [x] Five modes: `EXPLAIN`, `DEBUG`, `HINTS`, `IMPROVE`, `CHAT`
- [x] System prompt includes the student's measured skill profile, career goal and target gaps
- [x] Suggested follow-up questions and Markdown rendering (`RichText`)
- [x] Deterministic `DemoMentorEngine` fallback when no AI key is configured; every reply flagged `demo=true` and UI labelled "Demo engine · no live LLM"
- [~] Live OpenAI-compatible `/chat/completions` calls (`RestClient`) — implemented, not exercised because no API key is available in this environment
- [x] Rate limit 20 requests/min per user

## 5. Core Innovation 3 — Real-World Project Engine

- [x] Curated `ProjectBlueprints` library (7 projects) always available when live AI is off
- [x] AI project generation (`POST /api/projects/generate`, 201) calls the configured LLM only when live; otherwise falls back to a blueprint flagged `demo=true, aiGenerated=false`
- [x] Project detail: problem statement, business case, tech stack, functional/non-functional requirements, DB schema, API endpoints, testing, deployment, milestones
- [x] Lifecycle `GENERATED → IN_PROGRESS → SUBMITTED → EVALUATED` with milestone tracking (`PATCH /api/project-milestones/{id}`)
- [x] Honest deterministic evaluation: 45% milestone progress + 15% artifacts (GitHub/docs/deploy links) + 20% functional-requirement keyword match in notes + 20% docs/notes quality
- [x] Evaluation explicitly states that the GitHub repository was **not** fetched or cloned
- [x] AI narrative added only when live; otherwise deterministic and flagged demo
- [x] Evaluated projects record practical skill evidence and generate a readiness report snapshot
- [x] Project Engine page: library, generate form, milestones, submissions and evaluation panel

## 6. Supporting Modules

### Coding Lab
- [x] 8 seeded challenges with sample + hidden test cases, difficulty/category filters and search
- [x] In-browser Prism editor (Java, Python, C++, JavaScript) — no code execution in the browser or on the app server
- [x] `POST /api/challenges/{id}/run`, `/submit` and `POST /api/code/run` (Judge0 integration via `JUDGE0_BASE_URL`)
- [x] Judge0 language IDs: Java 62, Python 71, C++ 54, JavaScript 63; optional RapidAPI headers or self-hosted `X-Auth-Token`
- [x] **Demo fallback:** when Judge0 is not configured, code is inspected statically, saved as `DEMO_NOT_EXECUTED`, and **no skill evidence is recorded** — clearly labelled in UI and API (`demo=true`)
- [~] Live Judge0 execution — client implemented, not exercised (no Docker/Judge0 endpoint in this environment)
- [x] Submission history and per-test result display

### Industry Simulator
- [x] 6 scenario templates (Git, debugging, testing, code review, API design, agile delivery)
- [x] Starting a template copies it into a student attempt; rubric key points are hidden until submission
- [x] Deterministic keyword-coverage grading with synonyms, pass mark 60
- [x] Step coverage feedback, improvements list, practical evidence recorded for the mapped skill
- [x] Simulator page with scenario library, workspace, results and attempt history

### Code Review
- [x] Deterministic rule engine (`StaticCodeAnalyzer`) produces 7 dimension scores, findings and severity
- [x] Live AI findings merged and tagged `source=AI` only when AI is configured; local findings tagged `STATIC_ANALYSIS`
- [x] Demo narrative flagged; `automatedTestStatus=NOT_RUN` always (no test-pass claims)
- [x] Records practical evidence for `Clean Code & Review`
- [x] Code Review page: editor, dimension bars, findings filter, summary, strengths, recommendations, history

### Industry Readiness & Progress Reports
- [x] 7 weighted dimensions computed only from stored evidence; un-evidenced dimensions score 0
- [x] Default weights 25/20/20/10/10/10/5 stored in `platform_settings` key `readiness.weights`
- [x] Levels: Not assessed / Beginner / Emerging / Developing / Job Ready / Industry Ready
- [x] Admin weight update validates all 7 keys, each 0–100, and normalises to fractions summing to 1.0
- [x] Stored progress report snapshots (`GET/POST /api/progress/reports`, POST → 201)
- [x] Reports page with radar/area charts, dimension breakdown and snapshot viewer

### Portfolio
- [x] Private portfolio for the student (`GET/PUT /api/portfolio`) with headline, about, GitHub, LinkedIn
- [x] Public shareable portfolio at `/portfolio/:slug`; private or unknown slug → 404 via API and friendly page
- [x] Per-field sharing toggles: public visibility, show email, show projects, show scores
- [x] Verified competencies, projects, achievements and assessment record sourced from real data
- [x] Public page hides email, projects, scores and assessments according to toggles

### Dashboard & Settings
- [x] Dashboard aggregates only stored data (skills, gap, coding, roadmap, projects, feedback, readiness, next activity)
- [x] Demo submission not counted as solved (`codingSolved=0` for the seeded demo student)
- [x] Onboarding captures the required profile fields (degree, college, career goal)
- [x] Settings: profile edit, password change, theme toggle, runtime integration status; admin sees account panel
- [x] Forgot/reset password flow with clearly labelled development reset token (no email provider configured)
- [x] Light theme default, optional dark mode persisted in browser; responsive sidebar layout

### Admin Dashboard
- [x] `GET /api/admin/stats`: counters, average readiness, common gaps, student rows
- [x] Enable/disable accounts and manage roles; guards: no self-disable, no self-demote, last admin protected
- [x] Delete non-demo students with full cascade across dependent tables; admin/demo/self deletion blocked
- [x] Challenge CRUD; deletion blocked when submissions exist; create → 201, update → 200, delete → 200
- [x] Learning content overview grouped by skill with curated exercises and linked challenge counts
- [x] Editable readiness weights with live effective distribution preview
- [x] Admin page with tabs, Recharts gap analytics, search and modals

## 7. Demo Data & Honest Labelling

- [x] `SeedDataService` runs idempotently; catalogue (roles, skills, weights, challenges, templates) seeds when empty
- [x] Demo accounts and demo journey seed only when no users exist:
  - Admin: `admin@skillbridge.ai` / `Admin@1234` (demo, ADMIN)
  - Student: `demo.student@skillbridge.ai` / `Demo@1234` (demo, STUDENT, B.Tech CSE, Java Full Stack Developer goal)
- [x] Seeded demo journey: diagnostic assessment (overall 70.8, readiness 58.9 "Developing"), roadmap (7 weeks / 15 activities), evaluated project, code review, 3 simulation attempts, 2 mentor conversations, 1 `DEMO_NOT_EXECUTED` submission, 3 progress reports, public portfolio
- [x] Every demo artefact is labelled in API responses (`demo`, `aiGenerated`, `narrativeDemo`, `devNotice`) and in the UI ("Demo AI", "Demo data", "Demo engine")
- [x] Demo data clearly labelled and never presented as live AI output
- [x] Leftover test-account cleanup verified via admin delete cascade; database now holds only admin + demo student

## 8. Tests & Verification

- [x] `mvn test` — **10 tests passing**
  - `StaticCodeAnalyzerTest` (3): string equality / magic numbers / `printStackTrace`, unbalanced braces and empty catch, clean code and empty input produce no high-severity findings
  - `GradingAndReadinessTest` (3): rubric coverage rewards synonyms and partial answers, readiness level gates, default weights sum to 1.0
  - `JourneyIntegrationTest` (4): unauthenticated requests rejected (401), platform status reports demo mode when unconfigured, full student journey produces evidence-based results, admin can manage catalogue and protected accounts
- [x] API verification script (`backend/target/verify-api.ps1`) exercised every endpoint end-to-end against MySQL with HTTP status assertions
- [x] Demo account verification script (`backend/target/check-demo.ps1`) confirmed seeded values and demo labels
- [x] Frontend production build passes (`npm run build`); initial 1.25 MB single chunk split into vendor / charts / code-editor / icons chunks
- [x] Browser smoke test at `http://localhost:5173` (Chromium via in-app browser):
  - login as demo student, dashboard renders with zero console errors
  - all 11 student pages render with zero console errors
  - Code Review submit flow renders findings and scores with zero console errors
  - public portfolio renders; unknown slug shows private/not-found view
  - admin login and admin dashboard render with zero console errors
- [x] Defect found and fixed during browser smoke test: missing `prismjs/components/prism-c` import crashed the app on load (`prism-cpp` extends the C grammar) — verified fixed, syntax highlighting works
- [x] Live backend health `GET /api/health` returns `UP`

## 9. Documentation & Deliverables

- [x] `README.md` — setup, database, env vars, running, AI/Judge0 config, demo accounts, verification, limitations
- [x] `docs/ARCHITECTURE.md`
- [x] `docs/API_DOCUMENTATION.md`
- [x] `PROJECT_PLAN.md`, `TASKS.md`, `.env.example`, `database/schema.sql`
- [x] Swagger/OpenAPI available at runtime

## 10. Known Limitations / Not Claimed

- [~] **Live AI** was not exercised: no `AI_API_KEY` was available. All AI-assisted features return clearly labelled deterministic demo output in this environment. Configure `AI_API_KEY` to enable live LLM calls.
- [~] **Live Judge0 execution** was not exercised: Docker is not installed and no Judge0 endpoint was available. Submissions in this environment are stored as `DEMO_NOT_EXECUTED` with static feedback and no skill evidence.
- [~] **Docker** is not installed in this environment, so no container files were built or run. The app runs directly with Maven/Node against MySQL 8.
- [x] Password-reset emails are not sent; the reset token is returned as a clearly labelled development token.
- [x] Project evaluation never fetches GitHub repositories; artefact links are only checked for presence and format.
- [x] No automated test claims are made for user-submitted code in Code Review (`automatedTestStatus=NOT_RUN`).
- [x] Frontend has no ESLint configuration (`npm run lint` is a placeholder); verification relied on `vite build` and browser console checks.
- [x] Git repository initialised on branch `main` with an initial commit containing the full project (`.gitignore` excludes build output, dependencies, env files and logs); no remote is configured yet.
