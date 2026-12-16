# SkillBridge AI

**Bridge the gap between academic excellence and industry-ready practical coding skills.**

SkillBridge AI is a full-stack, AI-assisted practical skill transformation platform for students. It measures the distance between *what a student knows* (theory) and *what a student can build* (practice), then guides them through a personalised roadmap of coding practice, simulations, code reviews and real-world projects — updating every score from genuine platform evidence.

Built with **React 19 + Vite + Tailwind CSS** on the frontend and **Java 21 + Spring Boot 3.5 + MySQL 8** on the backend, with optional live **OpenAI-compatible AI** and **Judge0** code execution integrations and clearly labelled deterministic demo fallbacks.

---

## Table of Contents

1. [Three Core Innovations](#three-core-innovations)
2. [Feature Overview](#feature-overview)
3. [Tech Stack](#tech-stack)
4. [Repository Structure](#repository-structure)
5. [Prerequisites](#prerequisites)
6. [Quick Start](#quick-start)
7. [Environment Variables](#environment-variables)
8. [Demo Accounts & Demo Data](#demo-accounts--demo-data)
9. [Configuring a Live AI Provider](#configuring-a-live-ai-provider)
10. [Configuring Judge0 Code Execution](#configuring-judge0-code-execution)
11. [How Scores Work](#how-scores-work)
12. [Security](#security)
13. [Testing & Verification](#testing--verification)
14. [API Documentation](#api-documentation)
15. [Honest Limitations & Notes](#honest-limitations--notes)
16. [Troubleshooting](#troubleshooting)

---

## Three Core Innovations

| # | Innovation | What it does |
| --- | --- | --- |
| 1 | **Skill Gap Analyzer** | Combines theory (MCQ) scores and practical scores per skill from real activities, computes `gap = max(0, theory − practical)`, flags skill statuses (`GAP`, `STRONG`, `WEAK`, `DEVELOPING`, `NOT_ASSESSED`), lists missing industry skills, prioritised exercises and recommended projects. |
| 2 | **AI Coding Mentor** | A guided coding assistant with five modes — **Explain**, **Debug**, **Hints**, **Improve**, **Chat** — that receives the student's measured skill profile, gaps and career goal in its context. Conversations are persisted. Uses a live LLM when configured, otherwise a deterministic demo engine (every reply clearly labelled). |
| 3 | **Real-World Project Engine** | Generates industry-style projects (curated blueprint library or live AI), tracks milestones, collects GitHub/docs/deployment artefacts and evaluates submissions deterministically against milestones, artefacts, requirement coverage and notes quality — explicitly without fetching the GitHub repository. Evaluated projects feed skill evidence and readiness reports. |

All three share a single evidence store, creating the platform's feedback loop:

```
Assessment ──► Skill Gap ──► Roadmap ──► Coding Lab ──► Mentor ──► Project ──► Code Review
     ▲                                                                                  │
     └──────────────────────────── updated skill profile ◄──────────────────────────────┘
```

Every score on the platform comes from an actual graded activity. Un-assessed skills and un-evidenced readiness dimensions are `NOT_ASSESSED` / `0` — nothing is random or fabricated. Roadmap activity completion is progress tracking only and does not change skill scores.

---

## Feature Overview

**Student workspace**

- **Onboarding** — degree, branch, semester, CGPA, programming languages, technical skills and career goal.
- **Dashboard** — evidence-based overview: overall theory/practical scores, skill gap, readiness level, roadmap progress, coding stats, project progress, next recommended activity, recent feedback, charts (Recharts).
- **Skill Assessment** — diagnostic and final papers mixing theory MCQs with practical rubric-graded tasks; resume-safe in-progress papers; deterministic grading.
- **Skill Gap Analyzer** — per-skill theory vs practical comparison, gap chart, statuses, strongest/weakest skills, missing industry skills, priorities, recommended exercises/projects, narrative (live AI or labelled demo), one-click roadmap regeneration.
- **Learning Roadmap** — week-by-week plan generated from the weakest evidenced skills, plus a capstone week; activity status tracking.
- **Coding Lab** — 8 seeded challenges with sample and hidden test cases, difficulty/category filters, search, an in-browser Prism editor (Java, Python, C++, JavaScript) and a Judge0-backed run/submit flow.
- **AI Coding Mentor** — mode-based conversations with code attachment, Markdown-rendered replies, suggested follow-ups persisted per student.
- **Project Engine** — blueprint library (7 projects), generate project form, milestone checklist, submission of links/notes, deterministic evaluation with requirement coverage (`MET` / `PARTIAL` / `MISSING`), action items and warnings.
- **Industry Simulator** — 6 workflow scenarios (Git, debugging, testing, code review, API design, agile delivery) cloned into attempts, graded deterministically by rubric keyword coverage (pass mark 60), with feedback and evidence.
- **Code Review** — paste Java/Python/JavaScript/C++ code for a rule-based 7-dimension review (correctness, readability, naming, error handling, structure, performance, security), findings with line numbers and suggestions, optional live AI augmentation tagged by source, and practical evidence for `Clean Code & Review`.
- **My Portfolio** — private editor for headline, about, GitHub, LinkedIn and per-field sharing toggles; public page at `/portfolio/<slug>` that honours visibility toggles (private/unknown → 404/friendly page).
- **Progress Reports** — 7-dimension Industry Readiness radar/area charts, strengths, weaknesses, recommended actions, and stored snapshot reports.
- **Settings** — edit profile, change password, light/dark theme, runtime integration status.
- **Auth pages** — login, register, forgot password (development reset token — no email provider configured), reset password.

**Admin dashboard** (`/admin`)

- Platform counters, average readiness, common skill gaps chart, student table with search.
- Enable/disable accounts and manage roles (guards: no self-disable, no self-demote, last admin protected).
- Delete non-demo student accounts with full cascade; admin/demo/self deletion blocked.
- Coding challenge CRUD with test cases (deletion blocked when submissions exist).
- Learning content overview by skill; editable readiness weights (validated and normalised).

**UX**

- Premium SaaS layout with responsive sidebar, light theme by default and optional dark mode.
- Honest demo labelling throughout: topbar badges ("Demo AI", "Demo data"), page banners, and response flags (`demo`, `aiGenerated`, `narrativeDemo`, `devNotice`).

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Frontend | React 19, JavaScript (JSX), Vite 6, Tailwind CSS 3.4, React Router DOM 7, Axios, Lucide React, Recharts 3, `react-simple-code-editor` + PrismJS (offline, no CDN) |
| Backend | Java 21 language level, Spring Boot 3.5.3, Spring Web, Spring Data JPA, Hibernate, Spring Security + JWT (jjwt 0.12.6), Bean Validation, Actuator, springdoc-openapi 2.8.9, Lombok 1.18.42, Maven |
| Database | MySQL 8 (`utf8mb4`), Hibernate `ddl-auto=update`, reference DDL in `database/schema.sql` |
| AI | OpenAI-compatible `/chat/completions` via Spring `RestClient` (OpenAI, Groq, Together, OpenRouter, Ollama `/v1`, compatible gateways). Deterministic demo engine fallback when no API key is configured. |
| Code execution | Judge0 REST API (self-hosted or RapidAPI). Static-only demo fallback when unconfigured — **the app server never compiles or executes user code**. |
| Tests | JUnit 5, Spring Boot Test + MockMvc, H2 in MySQL compatibility mode for integration tests |

---

## Repository Structure

```
.
├── backend/                              Spring Boot 3.5.3 application
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/skillbridge/
│       │   ├── SkillBridgeApplication.java
│       │   ├── config/                   AppProperties, OpenApiConfig, SeedDataService
│       │   ├── controller/               15 REST controllers
│       │   ├── dto/                      DTO holder classes (Java records)
│       │   ├── entity/                   JPA entities + enums
│       │   ├── exception/                ApiException, GlobalExceptionHandler
│       │   ├── integration/ai/           AiClient, OpenAiCompatibleAiClient, AiService, ...
│       │   ├── integration/codeexecution/ Judge0Client, Judge0Language, ...
│       │   ├── repository/               Spring Data JPA repositories
│       │   ├── security/                 SecurityConfig, JwtService, JwtAuthenticationFilter, ...
│       │   ├── service/impl/             Business services (assessment, gap, roadmap, mentor, projects, ...)
│       │   └── util/                     StaticCodeAnalyzer, ProjectBlueprints, AssessmentBank, ...
│       ├── main/resources/application.properties
│       └── test/                         Unit + integration tests (H2)
├── frontend/                             React + Vite SPA
│   ├── src/
│   │   ├── App.jsx                       Route definitions and access gates
│   │   ├── lib/                          api.js (Axios), format.js (labels/formatters)
│   │   ├── context/                      AuthContext, ThemeContext, PlatformContext
│   │   ├── components/                   Layout, ProtectedRoute, CodeEditor, ui.jsx
│   │   └── pages/                        Student, admin and auth pages
│   ├── vite.config.js                    Dev proxy /api → localhost:8080, chunk splitting
│   └── package.json
├── database/schema.sql                   MySQL 8 reference DDL (24 tables, structure only)
├── docs/
│   ├── ARCHITECTURE.md                   Architecture, scoring model, security, data model
│   └── API_DOCUMENTATION.md              Endpoint + DTO reference with examples
├── PROJECT_PLAN.md                       Scope, phases, domain model
├── TASKS.md                              Maintained implementation/verification checklist
├── .env.example                          Environment template
├── .gitignore
└── README.md
```

---

## Prerequisites

| Tool | Version | Notes |
| --- | --- | --- |
| JDK | **21** (or newer running the build with `--release 21`) | `pom.xml` sets `maven-compiler-plugin` release 21; a JDK 21 installation is recommended |
| Maven | 3.9+ | `mvn -v` |
| Node.js | 18+ (20 LTS or newer recommended) | `node -v`; npm comes with Node |
| MySQL | 8.x | Running locally on `localhost:3306` (or any host/port you configure) |

Optional for live integrations:

- An API key for an OpenAI-compatible LLM provider (OpenAI, Groq, OpenRouter, Together, local Ollama, …).
- A Judge0 endpoint (self-hosted via Docker Compose, or RapidAPI's hosted Judge0).

---

## Quick Start

### 1. Create the MySQL database and user

Connect as a MySQL administrator and run:

```sql
CREATE DATABASE IF NOT EXISTS skillbridge CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'skillbridge'@'%' IDENTIFIED BY 'SkillBridge_Dev_2026!';
GRANT ALL PRIVILEGES ON skillbridge.* TO 'skillbridge'@'%';
FLUSH PRIVILEGES;
```

> Use your own strong password and put it in `DB_PASSWORD`. The backend default datasource URL includes `createDatabaseIfNotExist=true`, but the database **user** must exist before the backend starts.

Hibernate (`ddl-auto=update`) creates/updates all 24 tables on first startup. If you prefer to create the structure explicitly from the reference DDL first:

```bash
mysql -u root -p < database/schema.sql
```

(`database/schema.sql` includes `CREATE DATABASE ... skillbridge` and `USE skillbridge`, and contains structure only — seed data is inserted by the backend on first launch.)

### 2. Start the backend

Environment variables can be supplied through your shell, an IDE run configuration, or a `.env`-style loader (copy `.env.example` as a reference; Spring Boot itself reads OS environment variables, not `.env` files).

**PowerShell:**

```powershell
cd backend
$env:DB_HOST = "localhost"
$env:DB_PORT = "3306"
$env:DB_NAME = "skillbridge"
$env:DB_USER = "skillbridge"
$env:DB_PASSWORD = "SkillBridge_Dev_2026!"
$env:JWT_SECRET = "replace-with-a-long-random-secret-at-least-64-characters-long"
mvn spring-boot:run
```

**Bash / zsh:**

```bash
cd backend
export DB_HOST=localhost DB_PORT=3306 DB_NAME=skillbridge
export DB_USER=skillbridge DB_PASSWORD='SkillBridge_Dev_2026!'
export JWT_SECRET='replace-with-a-long-random-secret-at-least-64-characters-long'
mvn spring-boot:run
```

Or build a jar and run it:

```bash
cd backend
mvn -DskipTests package
java -jar target/skillbridge-backend-1.0.0.jar
```

The backend starts on `http://localhost:8080`. Check it with:

```bash
curl http://localhost:8080/api/health
# {"status":"UP","service":"skillbridge-ai","version":"1.0.0",...}
```

On first launch `SeedDataService` inserts the skill catalogue, challenges, simulation templates, project blueprints, readiness weights, demo accounts and the demo student journey.

### 3. Start the frontend

In a second terminal:

```bash
cd frontend
npm install          # add --ignore-scripts if npm post-install scripts are blocked in your environment
npm run dev
```

Open **http://localhost:5173**. The Vite dev server proxies `/api` to `http://localhost:8080` (override with `VITE_PROXY_TARGET` if your backend runs elsewhere).

Other frontend commands:

```bash
npm run build        # production build into frontend/dist
npm run preview      # serve the build on http://localhost:4173 (also proxies /api)
```

### 4. Sign in

| Role | Email | Password |
| --- | --- | --- |
| Student (demo) | `demo.student@skillbridge.ai` | `Demo@1234` |
| Admin (demo) | `admin@skillbridge.ai` | `Admin@1234` |

- Student app: http://localhost:5173 (after login, `/` dashboard)
- Admin dashboard: http://localhost:5173/admin
- Demo student's public portfolio: http://localhost:5173/portfolio/demo-student-2
- Swagger UI: http://localhost:8080/swagger-ui.html

---

## Environment Variables

All backend configuration is read from environment variables with local-development defaults in `backend/src/main/resources/application.properties`. See `.env.example` for a copyable template.

| Variable | Default | Description |
| --- | --- | --- |
| `DB_HOST` | `localhost` | MySQL host |
| `DB_PORT` | `3306` | MySQL port |
| `DB_NAME` | `skillbridge` | Database name |
| `DB_USER` | `skillbridge` | Database user |
| `DB_PASSWORD` | `SkillBridge_Dev_2026!` | Database password — change for non-local use |
| `JWT_SECRET` | dev-only default | HS256 signing secret; use a long random value (≥ 64 chars recommended) |
| `JWT_EXPIRATION_MS` | `86400000` | Token lifetime in ms (24 h) |
| `SERVER_PORT` | `8080` | Backend HTTP port |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:4173,http://localhost:3000` | Comma-separated browser origins allowed to call the API |
| `AI_PROVIDER` | `openai` | Display name of the provider (informational) |
| `AI_BASE_URL` | `https://api.openai.com/v1` | OpenAI-compatible base URL (the client posts to `{AI_BASE_URL}/chat/completions`) |
| `AI_MODEL` | `gpt-4o-mini` | Model name passed to the provider |
| `AI_API_KEY` | *(empty)* | API key. Empty → **demo mode** (no live LLM calls) |
| `AI_TIMEOUT_SECONDS` | `60` | AI request timeout |
| `JUDGE0_BASE_URL` | *(empty)* | Judge0 base URL, e.g. `http://localhost:2358`. Empty → **demo static mode** (no execution) |
| `JUDGE0_API_KEY` | *(empty)* | Self-hosted `X-Auth-Token`, or RapidAPI key |
| `JUDGE0_API_HOST` | *(empty)* | Set to the RapidAPI host (e.g. `judge0-ce.p.rapidapi.com`) to use RapidAPI headers |
| `JUDGE0_TIMEOUT_SECONDS` | `20` | Judge0 request timeout |
| `SEED_DEMO_DATA` | `true` | Seed demo accounts and demo journey on first launch (only applies when the `users` table is empty) |

Frontend build-time variables (optional):

| Variable | Default | Description |
| --- | --- | --- |
| `VITE_PROXY_TARGET` | `http://localhost:8080` | Backend URL used by the Vite dev/preview `/api` proxy |

> Secrets are only read by the backend. The frontend learns whether AI or Judge0 is live through `GET /api/platform/status`, which never returns keys.

---

## Demo Accounts & Demo Data

Seeding is idempotent and runs on backend startup:

- **Catalogue** (seeded when the relevant table is empty): roles, 17 skills, readiness weights, 8 coding challenges with test cases, 6 industry simulation templates, 7 project blueprints.
- **Demo accounts and journey** (seeded only when no users exist and `SEED_DEMO_DATA=true`):
  - **Admin:** `admin@skillbridge.ai` / `Admin@1234` — flagged `demo=true`, role `ADMIN`.
  - **Demo Student:** `demo.student@skillbridge.ai` / `Demo@1234` — flagged `demo=true`, B.Tech CSE, career goal Java Full Stack Developer. Seed journey includes:
    - completed diagnostic assessment (theory 100.0, practical 70.8, overall 70.8, theory→practice gap 29.2),
    - 12 evidenced skills, readiness 58.9 — level **Developing**,
    - a 7-week / 15-activity learning roadmap,
    - an evaluated real-world project, one code review, three completed simulations, two mentor conversations,
    - one coding submission stored as `DEMO_NOT_EXECUTED` (not counted as solved),
    - three progress report snapshots and a public portfolio at `/portfolio/demo-student-2`.

Demo data is always labelled. Re-seeding the demo journey requires clearing the database (or dropping and recreating `skillbridge`) and restarting the backend with `SEED_DEMO_DATA=true`.

---

## Configuring a Live AI Provider

Live AI is optional. Set `AI_API_KEY` (and optionally `AI_BASE_URL`, `AI_MODEL`, `AI_PROVIDER`) and restart the backend. `GET /api/platform/status` will then report `"aiLive": true`.

The client speaks the OpenAI-compatible `POST {AI_BASE_URL}/chat/completions` protocol:

| Provider | Example values |
| --- | --- |
| OpenAI | `AI_BASE_URL=https://api.openai.com/v1`, `AI_MODEL=gpt-4o-mini`, `AI_API_KEY=sk-...` |
| Groq | `AI_BASE_URL=https://api.groq.com/openai/v1`, `AI_MODEL=llama-3.3-70b-versatile`, `AI_API_KEY=gsk_...` |
| OpenRouter | `AI_BASE_URL=https://openrouter.ai/api/v1`, `AI_MODEL=<model-id>`, `AI_API_KEY=sk-or-...` |
| Ollama (local) | `AI_BASE_URL=http://localhost:11434/v1`, `AI_MODEL=llama3.1`, `AI_API_KEY=ollama` (any non-empty string) |

Used by: AI Coding Mentor replies, Skill Gap narrative, assessment result narrative, live project generation, project evaluation narrative, and Code Review narrative/extra findings. Every AI feature has a deterministic fallback; if a live call fails, the backend logs the error and falls back with `demo=true`/`live=false`.

**When no key is configured**, nothing is sent anywhere. Deterministic local engines generate responses and every affected response/UI element is marked as demo (`demo: true`, `narrativeDemo: true`, `aiGenerated: false`, `notice` / DEMO MODE banner).

---

## Configuring Judge0 Code Execution

Live code execution is optional. The application server **never** compiles or executes user code itself; submissions are only sent to a Judge0 endpoint when `JUDGE0_BASE_URL` is configured.

**Option A — self-hosted Judge0** (see the Judge0 project for its Docker Compose setup, typically exposing port 2358):

```bash
JUDGE0_BASE_URL=http://localhost:2358
JUDGE0_API_KEY=            # optional X-Auth-Token if your instance requires it
JUDGE0_API_HOST=           # empty
```

**Option B — RapidAPI hosted Judge0:**

```bash
JUDGE0_BASE_URL=https://judge0-ce.p.rapidapi.com
JUDGE0_API_KEY=<your RapidAPI key>
JUDGE0_API_HOST=judge0-ce.p.rapidapi.com
```

The client sends `POST {JUDGE0_BASE_URL}/submissions?base64_encoded=false&wait=true` with `X-Auth-Token` (self-hosted) or `X-RapidAPI-Key` / `X-RapidAPI-Host` (RapidAPI). Language IDs: Java 62, Python 71, C++ 54, JavaScript 63.

**When Judge0 is not configured**, run/submit requests return `status: "DEMO_NOT_EXECUTED"` with static-analysis hints and a clear message that code was not executed. The submission is stored with `demo=true`, and **no skill evidence is recorded**. The Coding Lab UI shows a warning banner explaining this.

---

## How Scores Work

**Skill evidence** (`student_skills`): per student and skill, incremental averages are maintained for theory and practical scores with evidence counts:

```
newScore = (oldScore × oldCount + score) / (oldCount + 1)
gap      = max(0, theoryScore − practicalScore)
```

Evidence sources: assessment theory MCQs and practical rubric tasks, genuinely executed coding submissions (`passed / total × 100`), code reviews (`Clean Code & Review`), simulation attempts (mapped skill), and project evaluations (project skills).

Skill status precedence: `NOT_ASSESSED` (no evidence) → `GAP` (theory evidence, theory ≥ 55, gap ≥ 20) → `STRONG` (practical evidence, practical ≥ 70, gap < 15) → `WEAK` (practical evidence, practical < 40) → `DEVELOPING`.

**Industry Readiness** (`GET /api/readiness`): seven dimensions computed only from stored evidence, with admin-configurable weights stored in `platform_settings` (`readiness.weights`):

| Key | Dimension | Default weight |
| --- | --- | --- |
| `coding` | Coding Ability | 0.25 |
| `problemSolving` | Problem Solving | 0.20 |
| `projectDevelopment` | Project Development | 0.20 |
| `debugging` | Debugging | 0.10 |
| `databaseApi` | Database & API Skills | 0.10 |
| `workflow` | Development Workflow | 0.10 |
| `communication` | Communication & Collaboration | 0.05 |

```
overall = Σ (dimension.score × dimension.weight / Σ weights)
```

Levels: `Not assessed`, `Beginner` (<30), `Emerging` (30–49), `Developing` (50–69), `Job Ready` (70–84), `Industry Ready` (≥85).

**Project evaluation** is deterministic:

```
score = 0.45 × milestone progress
      + 0.15 × artefact completeness (GitHub, docs, deployment)
      + 0.20 × functional-requirement keyword coverage in notes
      + 0.20 × documentation/notes quality
```

The evaluation response explicitly states that the GitHub repository was **not** fetched or inspected.

Full formulas and evidence sources are documented in [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).

---

## Security

- **Passwords**: BCrypt hashing (strength 10). Validation on registration, login, reset and change-password.
- **JWT**: stateless HS256 tokens signed with `JWT_SECRET` (default 24 h). Subject = email; changing email invalidates the token (the frontend signs out).
- **Roles**: `STUDENT`, `ADMIN`. `/api/admin/**` requires `ADMIN`; students receive `403`, anonymous requests `401`.
- **Disabled/deleted accounts**: login on a disabled account returns `403`; existing JWTs for disabled accounts are rejected with `401` immediately; deleted accounts yield `401 Invalid or expired token`.
- **DTO-only API**: controllers never serialise JPA entities.
- **Bean Validation** on request DTOs with a consistent error envelope including `fieldErrors`.
- **CORS** allow-list from `CORS_ALLOWED_ORIGINS`.
- **Rate limiting** (in-memory sliding window, `429` when exceeded): login 10/min and register 10/min per email, forgot-password 5 per 5 min per email, mentor 20/min, code run 30/min, code submit 20/min, project generate 10/min, code review 15/min per user.
- **Ownership checks**: student resources belonging to another student return `404`.
- **Admin guards**: no self-disable, no self-demote, last-admin protected, admin/demo/self deletion blocked, challenge deletion blocked when submissions exist.
- **Secrets** never reach the frontend; `GET /api/platform/status` exposes only booleans and non-sensitive names.

---

## Testing & Verification

### Backend tests

```bash
cd backend
mvn test
```

Uses JUnit 5 + Spring Boot Test + MockMvc against H2 in MySQL mode (`src/test/resources/application-test.properties`, demo seeding off, AI/Judge0 unconfigured). Current suite — **10 tests, all passing**:

- `StaticCodeAnalyzerTest` (3) — rule findings (string `==`, magic numbers, `printStackTrace`, unbalanced braces, empty catch), clean-code and empty-input behaviour.
- `GradingAndReadinessTest` (3) — rubric keyword coverage with synonyms and partial answers, readiness level gates, default weights sum to 1.0.
- `JourneyIntegrationTest` (4) — anonymous requests rejected (401), platform status reports demo mode, complete student journey (register → profile → assessment → submit → roadmap/gap → mentor → project → simulator → code review → readiness/report → portfolio) produces evidence-based results, admin catalogue/role/disable protections.

### Frontend build

```bash
cd frontend
npm run build
```

Production build succeeds (Vite 6; manual chunks for `vendor`, `charts`, `code-editor`, `icons`).

### End-to-end verification performed in the build environment

- Backend started against MySQL 8 and `/api/health` returned `UP`.
- Full API sweep against the running jar with HTTP status assertions for every endpoint (auth, profile, dashboard, assessments, skill gap, roadmap, coding, mentor, projects, simulator, code review, readiness/reports, portfolio, admin, error cases and admin guards).
- Demo data verified (seeded accounts, scores, readiness, roadmap, labels, portfolio visibility).
- Browser smoke test at `http://localhost:5173`: login as demo student, all 11 student pages, Code Review submit flow, public portfolio (valid + unknown slug), admin login and dashboard — zero console errors. A Prism grammar import-order bug found during this test was fixed.
- `database/schema.sql` validated by importing into a clean MySQL database (24 tables, 27 foreign keys).

See [`TASKS.md`](TASKS.md) for the itemised checklist and verification status.

---

## API Documentation

- **Runtime Swagger UI:** http://localhost:8080/swagger-ui.html
- **OpenAPI JSON:** http://localhost:8080/v3/api-docs
- **Full written reference with DTO fields and examples:** [`docs/API_DOCUMENTATION.md`](docs/API_DOCUMENTATION.md)

Quick conventions:

- Base URL: `http://localhost:8080/api` (or same-origin `/api` through the Vite proxy).
- Authenticated requests: `Authorization: Bearer <jwt>`.
- Errors use a consistent envelope: `{ "status", "error", "message", "path", "timestamp", "fieldErrors"? }`.
- Status codes: `201` for register, assessment start, mentor conversation create, project generate, code review, simulator start, progress report create, admin challenge create; `200` for most other successes; `401` unauthenticated; `403` forbidden/disabled login; `404` not found / private portfolio; `429` rate limited.

Public endpoints (no token): `POST /api/auth/register|login|forgot-password|reset-password`, `GET /api/health`, `GET /api/platform/status`, `GET /api/portfolio/public/{slug}`, OpenAPI/Swagger paths, `GET /actuator/health`.

---

## Honest Limitations & Notes

- **Live AI was not exercised in the build environment** — no `AI_API_KEY` was available. All AI-assisted features return clearly labelled deterministic demo output until you configure a key.
- **Live Judge0 execution was not exercised** — Docker was not installed and no Judge0 endpoint was available. Submissions are stored as `DEMO_NOT_EXECUTED` with static hints and no skill evidence until you configure `JUDGE0_BASE_URL`.
- **Docker** is not installed in the build environment, so no container images/compose files were built or run. The application runs directly with Maven and Node.
- **No email provider** is configured; forgot-password returns an explicitly labelled `devResetToken` (valid 30 minutes, stored in memory) and `devNotice`.
- **Project evaluation never fetches GitHub repositories** — artefact URLs are validated for presence/format only, and the API/UI say so explicitly.
- **Code Review runs no automated tests** — every review reports `automatedTestStatus: "NOT_RUN"`.
- **Rate limits and reset tokens are in-memory** — per-instance; use a shared store (e.g. Redis) if you scale to multiple backend replicas.
- **Roadmap progress ≠ skill evidence** — completing roadmap activities does not change skill scores.
- **Frontend lint** — no ESLint configuration; verification relies on `vite build` and browser console checks.
- **Git** — the project is initialised as a git repository on branch `main` with an initial commit; no remote is configured yet.
- **Demo student's roadmap progress** is 0% / 15 activities, and the seeded coding submission is not counted as solved (`codingSolved: 0`).

---

## Troubleshooting

| Problem | Fix |
| --- | --- |
| `Communications link failure` / `Connection refused` on backend start | MySQL is not running or `DB_HOST`/`DB_PORT` are wrong. Verify with `mysql -h <host> -P <port> -u skillbridge -p`. |
| `Access denied for user 'skillbridge'` | Create the user and grant privileges (see Quick Start step 1) or correct `DB_USER`/`DB_PASSWORD`. |
| Backend fails with "Table doesn't exist" | Let Hibernate create the schema (`spring.jpa.hibernate.ddl-auto=update`) or import `database/schema.sql` first. |
| `npm install` fails on Windows with `ERR_INVALID_ARG_TYPE` / `EPERM` | Run `npm install --ignore-scripts`. |
| Port already in use | Change `SERVER_PORT` (backend) or stop the conflicting process; frontend dev port is set in `frontend/vite.config.js`. |
| `mvn package` fails with "Unable to access jarfile" on Windows | A running backend may lock the jar; stop it first. |
| Frontend shows CORS errors | Call the API through the Vite dev/preview proxy, or add your frontend origin to `CORS_ALLOWED_ORIGINS` and restart the backend. |
| AI features still show "Demo AI" after setting a key | Restart the backend with `AI_API_KEY` set; check `GET /api/platform/status` for `aiLive: true`. |
| Want a clean re-seed of demo data | Drop and recreate the `skillbridge` database (or delete all rows) and restart the backend with `SEED_DEMO_DATA=true`. |

### Local build-environment note

In the environment where this project was built and verified, MySQL 8 ran on a local instance at port **3307** with database `skillbridge` and user `skillbridge`, so the backend was started with `DB_PORT=3307` (the checked-in defaults remain `localhost:3306`, which is what a standard MySQL install uses).
