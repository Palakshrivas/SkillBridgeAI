# SkillBridge AI — Project Plan

> **Bridge the gap between academic excellence and industry-ready practical coding skills.**

SkillBridge AI is an AI-powered practical skill transformation platform built around three
interconnected innovations:

1. **AI Skill Gap Analyzer** — measures the distance between *what a student knows* (theory)
   and *what a student can implement* (practice), using real assessment + coding evidence.
2. **AI Coding Mentor** — a guided, Socratic coding assistant (Explain / Debug / Hint / Improve)
   that adapts to the student's measured skill profile.
3. **Real-World Project Engine** — generates industry-style projects from the student's gaps,
   tracks milestones, and evaluates submitted work against the generated requirements.

All three share one evidence store, which creates the defining **feedback loop**:

```
Assessment → Skill Gap → Roadmap → Coding Lab → Mentor → Project → Code Review
      ↑                                                                    │
      └────────────────────── updated skill profile ←──────────────────────┘
```

---

## 1. Technology Stack

| Layer | Technology |
| --- | --- |
| Frontend | React 19, Vite, JavaScript, Tailwind CSS 3, React Router DOM 7, Axios, Lucide React, Recharts |
| Editor | react-simple-code-editor + PrismJS (offline, no CDN) |
| Backend | Java 21 language level, Spring Boot 3.5, Spring Web, Spring Data JPA, Hibernate, Spring Security, JWT, Bean Validation, Maven |
| Database | MySQL 8 (Hibernate `ddl-auto=update`, plus `database/schema.sql` reference schema) |
| AI | Provider-agnostic OpenAI-compatible client (Spring `RestClient`). Spring AI compatible config surface. Demo mode when no key is configured. |
| Code Execution | Judge0 REST integration (self-hosted or RapidAPI). Demo/static mode when unconfigured — **no arbitrary code is ever executed on the app server**. |
| Docs | springdoc-openapi (Swagger UI at `/swagger-ui.html`) |
| Tests | JUnit 5, MockMvc, H2 for repository/web slice tests |

## 2. Repository Layout

```
.
├── frontend/                 React + Vite SPA
│   └── src/{components,pages,layouts,services,hooks,context,routes,utils,assets}
├── backend/                  Spring Boot application
│   └── src/main/java/com/skillbridge/{config,controller,service,service/impl,
│        repository,entity,dto,mapper,security,exception,integration/ai,
│        integration/codeexecution,util}
├── database/schema.sql       Reference DDL
├── docs/API_DOCUMENTATION.md, docs/ARCHITECTURE.md
├── PROJECT_PLAN.md, TASKS.md, README.md, .env.example
```

## 3. Domain Model (23 entities + 1 join table = 24 tables)

`User`, `Role`, `StudentProfile`, `Skill`, `StudentSkill`, `Assessment`,
`AssessmentQuestion`, `AssessmentResult`, `CodingChallenge`, `CodingTestCase`,
`CodingSubmission`, `LearningRoadmap`, `LearningActivity`, `AIConversation`, `AIMessage`,
`Project`, `ProjectMilestone`, `ProjectSubmission`, `CodeReview`, `IndustrySimulation`,
`ProgressReport`, `PortfolioProfile`, plus `PlatformSetting` for admin-configurable weights.

Relationships: User↔StudentProfile (1:1), User↔Role (M:N), StudentProfile↔StudentSkill (1:N),
Skill↔StudentSkill (1:N), Assessment↔AssessmentQuestion (1:N), Assessment↔AssessmentResult (1:1),
Challenge↔TestCase (1:N), StudentProfile↔CodingSubmission (1:N), Roadmap↔Activity (1:N),
Conversation↔Message (1:N), Project↔Milestone (1:N), StudentProfile↔PortfolioProfile (1:1).

## 4. Implementation Phases

| Phase | Scope | Status |
| --- | --- | --- |
| 1 | Foundation: workspace inspection, DB provisioning, Spring Boot skeleton, entities, repositories, JWT auth, profile, React shell + dashboard | implemented |
| 2 | Assessment engine (theory + practical), evidence-based Skill Gap Analyzer, analytics | implemented |
| 3 | Coding Lab: editor, Judge0 service, challenges, submissions, test evaluation | implemented (Judge0 integration + labelled demo fallback) |
| 4 | AI Mentor: 4 modes, conversation persistence, skill-profile-aware context, demo mode | implemented |
| 5 | Project Engine: generation, milestones, submissions, AI evaluation | implemented |
| 6 | Industry Simulator, AI Code Review | implemented |
| 7 | Readiness score, portfolio, admin dashboard, progress reports | implemented |
| 8 | Tests, builds, end-to-end journey verification | see TASKS.md |

## 5. Scoring Model

**Skill evidence (per skill):**

```
theoryScore   = weighted mean of theory MCQ correctness (0-100)
practicalScore= weighted mean of practical task + coding-submission outcomes (0-100)
gap           = clamp(theoryScore - practicalScore, 0, 100)
```

Only *evidence-bearing* activities move a score: assessment answers, graded practical tasks,
accepted/rejected coding submissions, reviewed projects, code reviews. Nothing is random.

**Readiness score (configurable weights, default):**

| Dimension | Weight | Source |
| --- | --- | --- |
| Coding ability | 25% | coding submissions + practical assessment |
| Problem solving | 20% | DSA-tagged challenges + assessment |
| Project development | 20% | project milestone completion + evaluation score |
| Debugging | 10% | debugging challenges + debug-mode mentor use |
| Database & API | 10% | SQL/REST skill evidence |
| Development workflow | 10% | industry simulations |
| Communication | 5% | code review quality + documentation completeness |

## 6. Security Model

- BCrypt password hashing, stateless JWT (HS256, 24h), `SecurityFilterChain` with method/URL rules.
- Roles: `STUDENT`, `ADMIN`; admin endpoints under `/api/admin/**` require `ADMIN`.
- DTO-only API surface (JPA entities never serialized).
- Bean Validation on all request DTOs; global `@RestControllerAdvice`.
- CORS restricted to configured frontend origins.
- Rate limiting (in-memory token bucket) on AI and code-execution endpoints.
- Secrets only via environment variables (`DB_*`, `JWT_SECRET`, `AI_API_KEY`, `JUDGE0_*`).
