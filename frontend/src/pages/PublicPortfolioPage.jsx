import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  Activity,
  ArrowLeft,
  Award,
  Briefcase,
  ExternalLink,
  Github,
  Globe,
  Linkedin,
  Lock,
  Mail,
  Moon,
  ShieldCheck,
  Sun,
} from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { useTheme } from '../context/ThemeContext.jsx';
import { Badge, ProgressBar, ScoreRing, Spinner, StatusChip } from '../components/ui.jsx';
import { CATEGORY_LABELS, formatDate, scoreColor, titleCase } from '../lib/format.js';

export default function PublicPortfolioPage() {
  const { slug } = useParams();
  const { theme, toggleTheme } = useTheme();
  const [portfolio, setPortfolio] = useState(null);
  const [loading, setLoading] = useState(true);
  const [notFound, setNotFound] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setNotFound(false);
    setError('');
    api
      .get(`/portfolio/public/${encodeURIComponent(slug)}`)
      .then(({ data }) => {
        if (!cancelled) setPortfolio(data);
      })
      .catch((err) => {
        if (cancelled) return;
        if (err?.response?.status === 404) setNotFound(true);
        else setError(errorMessage(err, 'Unable to load this portfolio.'));
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [slug]);

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 dark:bg-slate-950 dark:text-slate-100">
      <header className="sticky top-0 z-20 border-b border-slate-200 bg-white/85 backdrop-blur-md dark:border-slate-800 dark:bg-slate-900/85">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-3 px-4 sm:px-6">
          <Link to="/" className="flex items-center gap-2.5">
            <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-brand-500 via-brand-600 to-violet-600 text-white shadow-glow">
              <Activity className="h-[18px] w-[18px]" strokeWidth={2.5} />
            </span>
            <span className="text-sm font-bold tracking-tight">
              SkillBridge <span className="text-brand-600 dark:text-brand-400">AI</span>
            </span>
          </Link>
          <div className="flex items-center gap-2">
            <span className="chip hidden bg-brand-50 text-brand-700 dark:bg-brand-500/15 dark:text-brand-300 sm:inline-flex">
              <ShieldCheck className="h-3.5 w-3.5" /> Verified student portfolio
            </span>
            <button
              type="button"
              onClick={toggleTheme}
              className="rounded-xl p-2.5 text-slate-500 hover:bg-slate-100 hover:text-slate-700 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-200"
              aria-label="Toggle theme"
            >
              {theme === 'dark' ? <Sun className="h-[18px] w-[18px]" /> : <Moon className="h-[18px] w-[18px]" />}
            </button>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:py-12">
        {loading ? (
          <div className="flex min-h-[50vh] flex-col items-center justify-center gap-3 text-slate-500">
            <Spinner className="h-7 w-7 text-brand-600" />
            <p className="text-sm">Loading portfolio…</p>
          </div>
        ) : notFound ? (
          <div className="mx-auto max-w-md py-16 text-center">
            <span className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-slate-100 text-slate-500 dark:bg-slate-800 dark:text-slate-300">
              <Lock className="h-7 w-7" />
            </span>
            <h1 className="mt-5 text-2xl font-bold tracking-tight">This portfolio is private or does not exist</h1>
            <p className="mt-2 text-sm leading-relaxed text-slate-500 dark:text-slate-400">
              The student has not made this portfolio public, or the link is incorrect. Ask them to enable public visibility from their SkillBridge portfolio page.
            </p>
            <Link to="/login" className="btn-secondary mt-6"><ArrowLeft className="h-4 w-4" /> Go to SkillBridge</Link>
          </div>
        ) : error ? (
          <div className="mx-auto max-w-md py-16 text-center">
            <h1 className="text-xl font-bold">Could not load this portfolio</h1>
            <p className="mt-2 text-sm text-slate-500 dark:text-slate-400">{error}</p>
          </div>
        ) : portfolio ? (
          <div className="space-y-6 animate-fade-in">
            {/* Hero */}
            <section className="card overflow-hidden">
              <div className="h-28 bg-gradient-to-r from-brand-600 via-brand-700 to-violet-700 sm:h-36" />
              <div className="px-6 pb-7 sm:px-8">
                <div className="flex flex-col gap-5 sm:flex-row sm:items-end sm:justify-between">
                  <div className="-mt-12 flex flex-col gap-4 sm:flex-row sm:items-end">
                    <div className="flex h-24 w-24 shrink-0 items-center justify-center rounded-3xl bg-white text-3xl font-bold text-brand-700 shadow-xl ring-4 ring-white dark:bg-slate-900 dark:text-brand-300 dark:ring-slate-900">
                      {(portfolio.fullName || 'S').split(' ').map((p) => p[0]).slice(0, 2).join('').toUpperCase()}
                    </div>
                    <div className="pb-1">
                      <h1 className="text-2xl font-bold tracking-tight sm:text-3xl">{portfolio.fullName}</h1>
                      <p className="mt-1 text-sm font-medium text-brand-700 dark:text-brand-300">{portfolio.headline}</p>
                    </div>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {portfolio.githubUsername && (
                      <a href={`https://github.com/${portfolio.githubUsername}`} target="_blank" rel="noreferrer" className="btn-secondary !px-3.5 !py-2 text-xs"><Github className="h-4 w-4" /> {portfolio.githubUsername}</a>
                    )}
                    {portfolio.linkedinUrl && (
                      <a href={portfolio.linkedinUrl} target="_blank" rel="noreferrer" className="btn-secondary !px-3.5 !py-2 text-xs"><Linkedin className="h-4 w-4" /> LinkedIn</a>
                    )}
                    {portfolio.showEmail && portfolio.email && (
                      <a href={`mailto:${portfolio.email}`} className="btn-primary !px-3.5 !py-2 text-xs"><Mail className="h-4 w-4" /> Contact</a>
                    )}
                  </div>
                </div>

                <div className="mt-5 flex flex-wrap items-center gap-x-5 gap-y-1.5 text-sm text-slate-600 dark:text-slate-400">
                  {[portfolio.degree, portfolio.branch].filter(Boolean).length > 0 && (
                    <span>{[portfolio.degree, portfolio.branch].filter(Boolean).join(' · ')}{portfolio.college ? ` — ${portfolio.college}` : ''}</span>
                  )}
                  {portfolio.semester && <span>Semester {portfolio.semester}</span>}
                  {portfolio.cgpa != null && <span>CGPA {portfolio.cgpa}</span>}
                </div>
                {portfolio.careerGoal && (
                  <p className="mt-2.5 inline-flex rounded-lg bg-brand-50 px-3 py-1.5 text-sm font-medium text-brand-800 dark:bg-brand-500/15 dark:text-brand-200">
                    Career goal: {portfolio.careerGoal}
                  </p>
                )}
                {portfolio.about && <p className="mt-4 max-w-3xl whitespace-pre-wrap text-sm leading-relaxed text-slate-600 dark:text-slate-400">{portfolio.about}</p>}

                {(portfolio.programmingLanguages || []).length > 0 && (
                  <div className="mt-5 flex flex-wrap items-center gap-1.5">
                    <span className="mr-1 text-xs font-semibold uppercase tracking-wide text-slate-400">Languages</span>
                    {portfolio.programmingLanguages.map((l) => <span key={l} className="chip bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300">{l}</span>)}
                  </div>
                )}
                {(portfolio.technicalSkills || []).length > 0 && (
                  <div className="mt-2 flex flex-wrap items-center gap-1.5">
                    <span className="mr-1 text-xs font-semibold uppercase tracking-wide text-slate-400">Skills</span>
                    {portfolio.technicalSkills.map((l) => <span key={l} className="chip bg-brand-50 text-brand-700 dark:bg-brand-500/15 dark:text-brand-300">{l}</span>)}
                  </div>
                )}
              </div>
            </section>

            {/* Readiness + competencies */}
            {portfolio.showScores ? (
              <div className="grid gap-5 lg:grid-cols-3">
                <section className="card flex flex-col items-center justify-center p-6">
                  <ScoreRing value={portfolio.readinessScore} size={148} stroke={12} />
                  <p className="mt-3 text-sm font-semibold">Career readiness</p>
                  <p className="mt-1 text-center text-xs leading-relaxed text-slate-500 dark:text-slate-400">
                    Evidence-based score from assessments, executed code, project evaluations, simulations and code reviews.
                  </p>
                </section>
                <section className="card p-6 lg:col-span-2">
                  <h2 className="section-title">Verified competencies</h2>
                  <p className="muted mt-0.5">Measured from real platform activity — not self-rated.</p>
                  {(portfolio.verifiedCompetencies || []).length === 0 ? (
                    <p className="mt-4 muted">No verified competencies to display yet.</p>
                  ) : (
                    <div className="mt-4 grid gap-x-8 gap-y-3.5 sm:grid-cols-2">
                      {portfolio.verifiedCompetencies.map((s) => (
                        <div key={s.skillId}>
                          <div className="mb-1 flex items-center justify-between gap-2 text-sm">
                            <span className="truncate font-medium text-slate-700 dark:text-slate-300">{s.name}</span>
                            <span className={`text-xs font-semibold tabular-nums ${scoreColor(s.practicalScore)}`}>{s.practicalScore}</span>
                          </div>
                          <ProgressBar value={s.practicalScore} className="h-1.5" />
                          <div className="mt-1 flex items-center justify-between text-[11px] text-slate-400">
                            <span>Theory {s.theoryScore} · {s.theoryEvidence + s.practicalEvidence} evidence records</span>
                            <StatusChip status={s.status} />
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </section>
              </div>
            ) : (
              <div className="card p-5 text-sm text-slate-500 dark:text-slate-400">
                <ShieldCheck className="mr-1.5 inline h-4 w-4" /> The student chose not to display their scores on the public portfolio.
              </div>
            )}

            {/* Projects */}
            {portfolio.showProjects && (
              <section className="card p-6 sm:p-8">
                <h2 className="section-title flex items-center gap-2 text-lg"><Briefcase className="h-5 w-5 text-violet-500" /> Projects ({(portfolio.projects || []).length})</h2>
                <p className="muted mt-0.5">Real-world projects built through the SkillBridge Project Engine.</p>
                {(portfolio.projects || []).length === 0 ? (
                  <p className="mt-4 muted">No public projects to display yet.</p>
                ) : (
                  <div className="mt-5 grid gap-4 md:grid-cols-2">
                    {portfolio.projects.map((p) => (
                      <article key={p.id} className="card-muted flex flex-col p-5">
                        <div className="flex items-start justify-between gap-3">
                          <div>
                            <h3 className="text-base font-semibold text-slate-900 dark:text-white">{p.title}</h3>
                            <div className="mt-1.5 flex flex-wrap gap-1.5">
                              <Badge>{CATEGORY_LABELS[p.category] || titleCase(p.category)}</Badge>
                              <Badge tone={p.difficulty}>{titleCase(p.difficulty)}</Badge>
                              {p.completed ? <Badge tone="COMPLETED">Completed</Badge> : <StatusChip status={p.status} />}
                            </div>
                          </div>
                          {p.evaluationScore != null && (
                            <div className="text-right">
                              <p className={`text-xl font-bold tabular-nums ${scoreColor(p.evaluationScore)}`}>{p.evaluationScore}</p>
                              <p className="text-[10px] uppercase tracking-wide text-slate-400">eval score</p>
                            </div>
                          )}
                        </div>
                        {!p.completed && <div className="mt-3"><ProgressBar value={p.progressPercent} showLabel /></div>}
                        <div className="mt-4 flex flex-wrap gap-2">
                          {p.githubUrl && <a href={p.githubUrl} target="_blank" rel="noreferrer" className="btn-secondary !px-3 !py-1.5 text-xs"><Github className="h-3.5 w-3.5" /> Repository <ExternalLink className="h-3 w-3" /></a>}
                          {p.deploymentUrl && <a href={p.deploymentUrl} target="_blank" rel="noreferrer" className="btn-secondary !px-3 !py-1.5 text-xs"><Globe className="h-3.5 w-3.5" /> Live demo <ExternalLink className="h-3 w-3" /></a>}
                        </div>
                      </article>
                    ))}
                  </div>
                )}
              </section>
            )}

            {/* Achievements + assessments */}
            {portfolio.showScores && (
              <div className="grid gap-5 lg:grid-cols-2">
                <section className="card p-6 sm:p-8">
                  <h2 className="section-title flex items-center gap-2 text-lg"><Award className="h-5 w-5 text-amber-500" /> Achievements</h2>
                  {(portfolio.achievements || []).length === 0 ? (
                    <p className="mt-4 muted">No achievements to display yet.</p>
                  ) : (
                    <ul className="mt-4 space-y-3.5">
                      {portfolio.achievements.map((a, i) => (
                        <li key={i} className="flex gap-3">
                          <span className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-amber-50 text-amber-600 dark:bg-amber-500/15 dark:text-amber-300"><Award className="h-[18px] w-[18px]" /></span>
                          <div>
                            <p className="text-sm font-semibold text-slate-800 dark:text-slate-100">{a.title}</p>
                            <p className="mt-0.5 text-sm leading-relaxed text-slate-500 dark:text-slate-400">{a.description}</p>
                            <p className="mt-1 text-[11px] text-slate-400">{formatDate(a.date)} · {titleCase(a.type)}</p>
                          </div>
                        </li>
                      ))}
                    </ul>
                  )}
                </section>
                <section className="card p-6 sm:p-8">
                  <h2 className="section-title text-lg">Assessment record</h2>
                  {(portfolio.assessments || []).length === 0 ? (
                    <p className="mt-4 muted">No completed assessments to display.</p>
                  ) : (
                    <ul className="mt-4 space-y-3">
                      {portfolio.assessments.map((a) => (
                        <li key={a.id} className="flex items-center justify-between gap-3 rounded-xl bg-slate-50 px-4 py-3 dark:bg-slate-800/60">
                          <div>
                            <p className="text-sm font-semibold text-slate-800 dark:text-slate-100">{titleCase(a.type)} assessment</p>
                            <p className="text-[11px] text-slate-400">{formatDate(a.completedAt)}</p>
                          </div>
                          <div className="flex items-center gap-4 text-center text-xs">
                            <div><p className={`text-base font-bold tabular-nums ${scoreColor(a.theoryScore)}`}>{a.theoryScore}</p><p className="text-[10px] uppercase tracking-wide text-slate-400">Theory</p></div>
                            <div><p className={`text-base font-bold tabular-nums ${scoreColor(a.practicalScore)}`}>{a.practicalScore}</p><p className="text-[10px] uppercase tracking-wide text-slate-400">Practical</p></div>
                          </div>
                        </li>
                      ))}
                    </ul>
                  )}
                </section>
              </div>
            )}

            <footer className="pb-4 text-center text-xs text-slate-400">
              Verified portfolio on SkillBridge AI{portfolio.demo ? ' · seeded demo profile' : ''} · updated {formatDate(portfolio.updatedAt)}
            </footer>
          </div>
        ) : null}
      </main>
    </div>
  );
}
