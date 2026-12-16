import { useCallback, useEffect, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  CheckCircle2,
  ChevronDown,
  Circle,
  Clock,
  GitBranch,
  Lightbulb,
  ListChecks,
  Play,
  RefreshCw,
  Send,
  Sparkles,
  XCircle,
} from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { Alert, Badge, DemoBadge, EmptyState, PageHeader, PageLoader, ProgressBar, ScoreRing, StatusChip } from '../components/ui.jsx';
import { SIMULATION_LABELS, formatDateTime, relativeTime, titleCase } from '../lib/format.js';

const TYPE_ICONS = {
  GIT: GitBranch,
  DEBUGGING: AlertTriangle,
  TESTING: CheckCircle2,
  CODE_REVIEW: ListChecks,
  API: Sparkles,
  AGILE: Clock,
};

function TypeIcon({ type, className = 'h-4 w-4' }) {
  const Icon = TYPE_ICONS[type] || ListChecks;
  return <Icon className={className} />;
}

export default function SimulatorPage() {
  const [overview, setOverview] = useState({ available: [], attempts: [] });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [attempt, setAttempt] = useState(null);
  const [startingId, setStartingId] = useState(null);
  const [answer, setAnswer] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [result, setResult] = useState(null);
  const [submitError, setSubmitError] = useState('');
  const [expandedAttemptId, setExpandedAttemptId] = useState(null);
  const [activeHistory, setActiveHistory] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get('/simulator');
      setOverview({ available: data?.available || [], attempts: data?.attempts || [] });
    } catch (err) {
      setError(errorMessage(err, 'Unable to load simulator scenarios.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const startScenario = async (templateId) => {
    setStartingId(templateId);
    setError('');
    setSubmitError('');
    try {
      const { data } = await api.post(`/simulator/scenarios/${templateId}/start`);
      setAttempt(data);
      setResult(null);
      setAnswer('');
      setActiveHistory(null);
      window.scrollTo({ top: 0, behavior: 'smooth' });
    } catch (err) {
      setError(errorMessage(err, 'Unable to start the scenario.'));
    } finally {
      setStartingId(null);
    }
  };

  const submitAttempt = async (id, text) => {
    setSubmitting(true);
    setSubmitError('');
    try {
      const { data } = await api.post(`/simulator/attempts/${id}/submit`, { answer: text });
      setResult(data);
      await load();
      window.scrollTo({ top: 0, behavior: 'smooth' });
    } catch (err) {
      setSubmitError(errorMessage(err, 'Unable to submit your response.'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    if (!answer.trim()) {
      setSubmitError('Write your response before submitting.');
      return;
    }
    submitAttempt(attempt.id, answer);
  };

  const closeAttempt = () => {
    setAttempt(null);
    setResult(null);
    setAnswer('');
    setSubmitError('');
  };

  const viewAttempt = (a) => {
    setActiveHistory(a);
    setAnswer(a.submittedAnswer || '');
    setResult(
      a.status === 'COMPLETED'
        ? {
            simulationId: a.id,
            score: a.score ?? 0,
            passed: (a.score ?? 0) >= 60,
            stepCoverage: [],
            feedback: a.feedback,
            improvements: [],
            completedAt: a.completedAt,
          }
        : null,
    );
    setAttempt(a);
    setSubmitError('');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  // ------------------------------------------------------------------ attempt workspace
  if (attempt) {
    const steps = attempt.steps || [];
    const completed = attempt.status === 'COMPLETED' || result;
    const score = result?.score ?? attempt.score ?? 0;
    const passed = result?.passed ?? score >= 60;
    return (
      <div className="space-y-5 animate-fade-in">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <button type="button" className="btn-secondary !py-2 text-xs" onClick={closeAttempt}>
            <ArrowLeft className="h-4 w-4" /> Back to simulator
          </button>
          <div className="flex flex-wrap items-center gap-2">
            <Badge tone={attempt.difficulty}>{titleCase(attempt.difficulty)}</Badge>
            <Badge><TypeIcon type={attempt.scenarioType} className="h-3 w-3" /> {SIMULATION_LABELS[attempt.scenarioType] || titleCase(attempt.scenarioType)}</Badge>
            <StatusChip status={attempt.status} />
            {attempt.demo && <DemoBadge>Seeded demo attempt</DemoBadge>}
          </div>
        </div>

        <PageHeader
          icon={TypeIconFor(attempt.scenarioType)}
          title={attempt.title}
          subtitle={`Started ${formatDateTime(attempt.startedAt)}${attempt.completedAt ? ` · Completed ${formatDateTime(attempt.completedAt)}` : ''}`}
        />

        {submitError && <Alert tone="error">{submitError}</Alert>}

        {result && (
          <section className={`card overflow-hidden border-2 ${passed ? 'border-emerald-300 dark:border-emerald-500/40' : 'border-rose-300 dark:border-rose-500/40'}`}>
            <div className="flex flex-col gap-5 p-6 sm:flex-row sm:items-center">
              <ScoreRing value={score} size={120} stroke={11} />
              <div className="min-w-0 flex-1">
                <span className={`chip ${passed ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300' : 'bg-rose-50 text-rose-700 dark:bg-rose-500/10 dark:text-rose-300'}`}>
                  {passed ? <CheckCircle2 className="h-3.5 w-3.5" /> : <XCircle className="h-3.5 w-3.5" />} {passed ? 'Passed' : 'Not passed'} · pass mark 60
                </span>
                <h2 className="mt-2 text-lg font-bold tracking-tight text-slate-900 dark:text-white">
                  {passed ? 'Strong workplace response' : 'Needs more depth — review the gaps below'}
                </h2>
                <p className="mt-1.5 whitespace-pre-wrap text-sm leading-relaxed text-slate-600 dark:text-slate-400">{result.feedback}</p>
                <p className="mt-2 text-[11px] text-slate-400">
                  Deterministic rubric grading: your answer is checked for coverage of each step's key points (synonyms accepted). Completed scenarios record practical evidence for this skill.
                </p>
              </div>
            </div>

            {(result.stepCoverage || []).length > 0 && (
              <div className="border-t border-slate-200 bg-slate-50/60 px-6 py-5 dark:border-slate-800 dark:bg-slate-800/30">
                <h3 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Step coverage</h3>
                <ul className="mt-3 grid gap-2.5 md:grid-cols-2">
                  {result.stepCoverage.map((sc, i) => (
                    <li key={i} className={`rounded-xl border p-3.5 ${sc.covered ? 'border-emerald-200 bg-white dark:border-emerald-500/30 dark:bg-slate-900' : 'border-amber-200 bg-white dark:border-amber-500/30 dark:bg-slate-900'}`}>
                      <div className="flex items-start gap-2">
                        {sc.covered ? <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600 dark:text-emerald-400" /> : <Circle className="mt-0.5 h-4 w-4 shrink-0 text-amber-500" />}
                        <div className="min-w-0">
                          <p className="text-sm font-semibold text-slate-800 dark:text-slate-100">{sc.title}</p>
                          {(sc.matchedKeyPoints || []).length > 0 && (
                            <p className="mt-1.5 text-xs text-emerald-700 dark:text-emerald-300"><strong>Covered:</strong> {sc.matchedKeyPoints.join(', ')}</p>
                          )}
                          {(sc.missedKeyPoints || []).length > 0 && (
                            <p className="mt-1 text-xs text-amber-700 dark:text-amber-300"><strong>Missed:</strong> {sc.missedKeyPoints.join(', ')}</p>
                          )}
                        </div>
                      </div>
                    </li>
                  ))}
                </ul>
              </div>
            )}

            {(result.improvements || []).length > 0 && (
              <div className="border-t border-slate-200 px-6 py-5 dark:border-slate-800">
                <h3 className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-slate-500"><Lightbulb className="h-3.5 w-3.5" /> How to improve</h3>
                <ul className="mt-2 space-y-1.5 text-sm text-slate-700 dark:text-slate-300">
                  {result.improvements.map((imp, i) => <li key={i} className="flex gap-2"><span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-brand-500" /><span className="leading-relaxed">{imp}</span></li>)}
                </ul>
              </div>
            )}
          </section>
        )}

        <div className="grid gap-5 lg:grid-cols-12">
          <section className="card p-6 lg:col-span-7">
            <h2 className="section-title">Scenario briefing</h2>
            <p className="mt-2 whitespace-pre-wrap text-sm leading-relaxed text-slate-600 dark:text-slate-400">{attempt.description}</p>
            {attempt.expectedOutcome && (
              <p className="mt-3 rounded-xl bg-brand-50/70 px-3.5 py-2.5 text-sm leading-relaxed text-brand-900 dark:bg-brand-500/10 dark:text-brand-100">
                <strong className="font-semibold">Expected outcome:</strong> {attempt.expectedOutcome}
              </p>
            )}
            <ol className="mt-5 space-y-3">
              {steps.map((st, i) => (
                <li key={st.index ?? i} className="rounded-xl border border-slate-200 bg-white p-4 dark:border-slate-700 dark:bg-slate-900">
                  <div className="flex items-start gap-3">
                    <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-brand-50 text-xs font-bold text-brand-700 dark:bg-brand-500/15 dark:text-brand-300">{i + 1}</span>
                    <div className="min-w-0">
                      <p className="text-sm font-semibold text-slate-800 dark:text-slate-100">{st.title}</p>
                      <p className="mt-1 whitespace-pre-wrap text-sm leading-relaxed text-slate-600 dark:text-slate-400">{st.instruction}</p>
                      {st.hint && !completed && (
                        <details className="mt-2 text-xs text-slate-500 dark:text-slate-400">
                          <summary className="cursor-pointer font-medium text-brand-600 dark:text-brand-300"><Lightbulb className="mr-1 inline h-3 w-3" /> Hint</summary>
                          <p className="mt-1.5 leading-relaxed">{st.hint}</p>
                        </details>
                      )}
                    </div>
                  </div>
                </li>
              ))}
            </ol>
          </section>

          <section className="card flex flex-col p-6 lg:col-span-5">
            <h2 className="section-title flex items-center gap-2"><Send className="h-4 w-4 text-brand-500" /> Your response</h2>
            {completed ? (
              <>
                <p className="muted mt-1">This attempt is completed. Your submitted response is shown below.</p>
                <div className="mt-3 flex-1 whitespace-pre-wrap rounded-xl border border-slate-200 bg-slate-50 p-4 text-sm leading-relaxed text-slate-700 dark:border-slate-700 dark:bg-slate-800/50 dark:text-slate-300">
                  {attempt.submittedAnswer || answer || '(no response recorded)'}
                </div>
              </>
            ) : (
              <form onSubmit={handleSubmit} className="mt-3 flex flex-1 flex-col">
                <p className="text-xs leading-relaxed text-slate-500 dark:text-slate-400">
                  Write a clear, structured response that addresses every step. Mention concrete commands, checks and reasoning — the rubric looks for key points per step.
                </p>
                <textarea
                  rows={16}
                  className="input mt-3 flex-1 resize-y font-mono text-[13px] leading-relaxed"
                  placeholder="Type your response here…"
                  value={answer}
                  onChange={(e) => setAnswer(e.target.value)}
                  maxLength={12000}
                  aria-label="Your response"
                />
                <div className="mt-1.5 flex items-center justify-between text-[11px] text-slate-400">
                  <span>Minimum effort matters — short answers rarely cover the key points.</span>
                  <span className="tabular-nums">{answer.length}/12000</span>
                </div>
                <button type="submit" className="btn-primary mt-3 w-full" disabled={submitting}>
                  {submitting ? <RefreshCw className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}
                  {submitting ? 'Grading…' : 'Submit response'}
                </button>
              </form>
            )}
          </section>
        </div>
      </div>
    );
  }

  // ------------------------------------------------------------------ overview
  const { available, attempts } = overview;
  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        icon={GitBranch}
        title="Industry Simulator"
        subtitle="Practise the non-coding moments of a software job: debugging under pressure, Git and PR etiquette, API design reviews, testing strategy and agile delivery. Responses are graded deterministically against scenario rubrics."
        actions={<button type="button" className="btn-secondary" onClick={load} disabled={loading}><RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} /> Refresh</button>}
      />

      {error && <Alert tone="error">{error}</Alert>}

      {loading ? (
        <PageLoader label="Loading workplace scenarios…" />
      ) : (
        <>
          <section>
            <h2 className="mb-3 text-sm font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">Available scenarios ({available.length})</h2>
            {available.length === 0 ? (
              <EmptyState icon={ListChecks} title="No scenarios available" description="An administrator needs to seed the simulation templates." />
            ) : (
              <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
                {available.map((s) => (
                  <article key={s.id} className="card flex flex-col p-5">
                    <div className="flex items-start justify-between gap-3">
                      <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-50 text-brand-600 dark:bg-brand-500/15 dark:text-brand-300">
                        <TypeIcon type={s.scenarioType} className="h-5 w-5" />
                      </span>
                      <div className="flex flex-wrap justify-end gap-1.5">
                        <Badge tone={s.difficulty}>{titleCase(s.difficulty)}</Badge>
                        <Badge>{SIMULATION_LABELS[s.scenarioType] || titleCase(s.scenarioType)}</Badge>
                      </div>
                    </div>
                    <h3 className="mt-3.5 text-base font-semibold text-slate-900 dark:text-white">{s.title}</h3>
                    <p className="mt-1.5 line-clamp-3 flex-1 text-sm leading-relaxed text-slate-600 dark:text-slate-400">{s.description}</p>
                    <div className="mt-3 flex items-center gap-2 text-xs text-slate-400">
                      <ListChecks className="h-3.5 w-3.5" /> {(s.steps || []).length} steps
                      {s.expectedOutcome && <span className="truncate">· {s.expectedOutcome}</span>}
                    </div>
                    <button type="button" className="btn-primary mt-4 w-full" onClick={() => startScenario(s.id)} disabled={startingId === s.id}>
                      {startingId === s.id ? <RefreshCw className="h-4 w-4 animate-spin" /> : <Play className="h-4 w-4" />}
                      {startingId === s.id ? 'Starting…' : 'Start scenario'}
                    </button>
                  </article>
                ))}
              </div>
            )}
          </section>

          <section>
            <h2 className="mb-3 text-sm font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">My attempts ({attempts.length})</h2>
            {attempts.length === 0 ? (
              <EmptyState icon={Clock} title="No attempts yet" description="Start a scenario above. Completed scenarios record practical skill evidence." />
            ) : (
              <div className="space-y-3">
                {attempts.map((a) => {
                  const open = expandedAttemptId === a.id;
                  const completed = a.status === 'COMPLETED';
                  return (
                    <article key={a.id} className="card overflow-hidden">
                      <div className="flex flex-col gap-3 p-5 sm:flex-row sm:items-center sm:justify-between">
                        <div className="flex min-w-0 items-start gap-3">
                          <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300">
                            <TypeIcon type={a.scenarioType} />
                          </span>
                          <div className="min-w-0">
                            <p className="truncate text-sm font-semibold text-slate-800 dark:text-slate-100">{a.title}</p>
                            <div className="mt-1.5 flex flex-wrap items-center gap-1.5 text-[11px] text-slate-500 dark:text-slate-400">
                              <StatusChip status={a.status} />
                              <Badge>{SIMULATION_LABELS[a.scenarioType] || titleCase(a.scenarioType)}</Badge>
                              {a.demo && <DemoBadge>Demo attempt</DemoBadge>}
                              <span>{completed ? `Completed ${relativeTime(a.completedAt)}` : `Started ${relativeTime(a.startedAt)}`}</span>
                            </div>
                          </div>
                        </div>
                        <div className="flex shrink-0 items-center gap-3">
                          {completed && a.score != null && (
                            <div className="w-24">
                              <div className="mb-1 text-right text-xs font-semibold tabular-nums text-slate-700 dark:text-slate-200">{a.score}/100</div>
                              <ProgressBar value={a.score} className="h-1.5" />
                            </div>
                          )}
                          <button type="button" className="btn-ghost !px-2.5 !py-1.5 text-xs" onClick={() => setExpandedAttemptId(open ? null : a.id)}>
                            {open ? 'Hide' : 'Feedback'} <ChevronDown className={`h-3.5 w-3.5 transition ${open ? 'rotate-180' : ''}`} />
                          </button>
                          {completed ? (
                            <button type="button" className="btn-secondary !px-3 !py-1.5 text-xs" onClick={() => viewAttempt(a)}>View response</button>
                          ) : (
                            <button type="button" className="btn-primary !px-3 !py-1.5 text-xs" onClick={() => viewAttempt(a)}>Resume <Play className="h-3.5 w-3.5" /></button>
                          )}
                        </div>
                      </div>
                      {open && (
                        <div className="border-t border-slate-100 bg-slate-50/60 px-5 py-4 text-sm dark:border-slate-800 dark:bg-slate-800/30">
                          {a.feedback ? (
                            <p className="whitespace-pre-wrap leading-relaxed text-slate-600 dark:text-slate-400">{a.feedback}</p>
                          ) : (
                            <p className="text-slate-500 dark:text-slate-400">No feedback yet — submit your response to receive rubric feedback.</p>
                          )}
                        </div>
                      )}
                    </article>
                  );
                })}
              </div>
            )}
          </section>

          <Alert tone="info">
            Each completed scenario becomes practical evidence for the mapped skill (Git → Git & GitHub Workflow, Debugging → Debugging, API → REST API Design,
            Testing/Code Review → Testing & Code Quality, Agile → Agile & Collaboration). Scores are deterministic rubric coverage — no AI is involved in grading.
          </Alert>
        </>
      )}
    </div>
  );
}

function TypeIconFor(type) {
  return TYPE_ICONS[type] || ListChecks;
}
