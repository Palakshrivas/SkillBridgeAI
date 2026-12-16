import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, ArrowRight, CheckCircle2, ClipboardCheck, Clock, FileText, ListChecks, RotateCcw, Send, Sparkles, Target } from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import {
  Alert,
  Badge,
  DemoBadge,
  EmptyState,
  PageHeader,
  PageLoader,
  ProgressBar,
  RichText,
  ScoreRing,
  StatusChip,
} from '../components/ui.jsx';
import { formatDateTime, scoreColor, titleCase } from '../lib/format.js';

export default function SkillAssessmentPage() {
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [starting, setStarting] = useState(false);
  const [detail, setDetail] = useState(null); // in-progress or completed assessment detail
  const [answers, setAnswers] = useState({});
  const [section, setSection] = useState('THEORY');
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState('');
  const [result, setResult] = useState(null);
  const [busyId, setBusyId] = useState(null);

  const loadHistory = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get('/assessments');
      setHistory(data);
    } catch (err) {
      setError(errorMessage(err, 'Unable to load assessments.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadHistory();
  }, [loadHistory]);

  const scrollTop = () => window.scrollTo({ top: 0, behavior: 'smooth' });

  const start = async (type) => {
    setStarting(true);
    setError('');
    setSubmitError('');
    try {
      const { data } = await api.post(`/assessments/start?type=${type}`);
      setResult(null);
      setAnswers({});
      setSection('THEORY');
      setDetail(data);
      scrollTop();
    } catch (err) {
      setError(errorMessage(err, 'Unable to start the assessment.'));
    } finally {
      setStarting(false);
    }
  };

  const openAssessment = async (id) => {
    setBusyId(id);
    setError('');
    setSubmitError('');
    try {
      const summary = history.find((h) => h.id === id);
      if (summary?.status === 'COMPLETED') {
        const { data } = await api.get(`/assessments/${id}/result`);
        setDetail(null);
        setResult(data);
      } else {
        const { data } = await api.get(`/assessments/${id}`);
        setResult(null);
        setAnswers({});
        setSection('THEORY');
        setDetail(data);
      }
      scrollTop();
    } catch (err) {
      setError(errorMessage(err, 'Unable to open the assessment.'));
    } finally {
      setBusyId(null);
    }
  };

  const theory = detail?.theoryQuestions || [];
  const practical = detail?.practicalQuestions || [];
  const allQuestions = useMemo(
    () => [
      ...theory.map((q) => ({ ...q, section: 'THEORY' })),
      ...practical.map((q) => ({ ...q, section: 'PRACTICAL' })),
    ],
    [theory, practical],
  );
  const answeredCount = allQuestions.filter((q) => (answers[q.id] ?? '').toString().trim() !== '').length;
  const total = allQuestions.length;

  const setAnswer = (id, value) => setAnswers((a) => ({ ...a, [id]: value }));

  const submit = async () => {
    setSubmitting(true);
    setSubmitError('');
    try {
      const payload = {};
      Object.entries(answers).forEach(([id, value]) => {
        if (value !== null && value !== undefined && String(value).trim() !== '') payload[id] = String(value);
      });
      const { data } = await api.post(`/assessments/${detail.summary.id}/submit`, { answers: payload });
      setDetail(null);
      setResult(data);
      scrollTop();
      loadHistory();
    } catch (err) {
      setSubmitError(errorMessage(err, 'Unable to submit the assessment. Please try again.'));
    } finally {
      setSubmitting(false);
    }
  };

  // ---------------------------------------------------------------- result view
  if (result) {
    return (
      <div className="space-y-6 animate-fade-in">
        <PageHeader
          icon={ClipboardCheck}
          title="Assessment result"
          subtitle={`${titleCase(result.type)} assessment · submitted ${formatDateTime(result.generatedAt)}`}
          badge={result.demo ? <DemoBadge>Demo narrative</DemoBadge> : null}
          actions={
            <>
              <button type="button" className="btn-secondary" onClick={() => { setResult(null); loadHistory(); }}>
                <ArrowLeft className="h-4 w-4" /> All assessments
              </button>
              <Link to="/skill-gap" className="btn-primary">
                <Target className="h-4 w-4" /> Open Skill Gap Analyzer
              </Link>
            </>
          }
        />

        <div className="grid gap-5 lg:grid-cols-3">
          <section className="card p-6 lg:col-span-2">
            <div className="flex flex-col gap-6 sm:flex-row sm:items-center">
              <div className="flex shrink-0 items-center justify-center gap-6 sm:justify-start">
                <div className="text-center">
                  <ScoreRing value={result.theoryScore} size={116} stroke={10} />
                  <p className="mt-2 text-xs font-semibold uppercase tracking-wide text-slate-500">Theory score</p>
                  <p className="text-[11px] text-slate-400">{result.theoryCorrect}/{result.theoryTotal} correct</p>
                </div>
                <div className="text-center">
                  <ScoreRing value={result.practicalScore} size={116} stroke={10} />
                  <p className="mt-2 text-xs font-semibold uppercase tracking-wide text-slate-500">Practical score</p>
                  <p className="text-[11px] text-slate-400">{result.practicalPointsEarned}/{result.practicalPointsPossible} pts</p>
                </div>
              </div>
              <div className="min-w-0 flex-1 rounded-xl bg-slate-50 p-4 dark:bg-slate-800/60">
                <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Theory → practice gap</p>
                <p className={`mt-1 text-3xl font-bold tabular-nums ${result.gapScore >= 20 ? 'text-rose-600 dark:text-rose-400' : 'text-emerald-600 dark:text-emerald-400'}`}>
                  {result.gapScore} <span className="text-sm font-semibold text-slate-400">points</span>
                </p>
                <p className="mt-1.5 text-xs leading-relaxed text-slate-600 dark:text-slate-400">
                  {result.gapScore >= 20
                    ? 'You understand more than you have demonstrated in practice yet. Hands-on tasks and projects will close this gap fastest.'
                    : 'Your theory and practical performance are well aligned.'}
                </p>
                <p className="mt-2 text-[11px] text-slate-400">
                  Theory is graded by correct option index; practical answers are graded deterministically against rubric groups (keyword coverage).
                </p>
              </div>
            </div>
          </section>

          <section className="card p-6">
            <h2 className="section-title flex items-center gap-2"><Sparkles className="h-4 w-4 text-brand-500" /> Assessment narrative</h2>
            {result.demo && (
              <p className="mt-2 rounded-lg bg-amber-50 px-3 py-2 text-[11px] leading-relaxed text-amber-800 dark:bg-amber-500/10 dark:text-amber-300">
                DEMO MODE — this narrative was produced locally by SkillBridge's deterministic demo engine, not by a live LLM.
                Configure <code className="font-mono">AI_API_KEY</code> on the backend for live AI narratives.
              </p>
            )}
            <div className="mt-3 text-slate-700 dark:text-slate-300">
              <RichText text={result.narrative} />
            </div>
          </section>
        </div>

        <div className="grid gap-5 lg:grid-cols-3">
          <section className="card p-6">
            <h2 className="section-title">Priorities</h2>
            <div className="mt-4 space-y-4 text-sm">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wide text-emerald-600 dark:text-emerald-400">Strongest evidenced skills</p>
                <div className="mt-1.5 flex flex-wrap gap-1.5">
                  {(result.strongestSkills || []).length ? result.strongestSkills.map((s) => <Badge key={s} tone="STRONG">{s}</Badge>) : <span className="muted">Not enough evidence yet.</span>}
                </div>
              </div>
              <div>
                <p className="text-xs font-semibold uppercase tracking-wide text-rose-600 dark:text-rose-400">Weakest evidenced skills</p>
                <div className="mt-1.5 flex flex-wrap gap-1.5">
                  {(result.weakestSkills || []).length ? result.weakestSkills.map((s) => <Badge key={s} tone="GAP">{s}</Badge>) : <span className="muted">Not enough evidence yet.</span>}
                </div>
              </div>
              {(result.missingIndustrySkills || []).length > 0 && (
                <div>
                  <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Missing industry skills (no evidence yet)</p>
                  <div className="mt-1.5 flex flex-wrap gap-1.5">
                    {result.missingIndustrySkills.map((s) => <Badge key={s} tone="NOT_ASSESSED">{s}</Badge>)}
                  </div>
                </div>
              )}
            </div>
          </section>

          <section className="card p-6">
            <h2 className="section-title">Recommended next actions</h2>
            <p className="mt-4 text-xs font-semibold uppercase tracking-wide text-slate-500">Exercises</p>
            <ul className="mt-1.5 space-y-1.5 text-sm text-slate-700 dark:text-slate-300">
              {(result.recommendedExercises || []).map((e, i) => <li key={i} className="flex gap-2"><span className="mt-1.5 h-1 w-1 shrink-0 rounded-full bg-brand-500" />{e}</li>)}
            </ul>
            <p className="mt-4 text-xs font-semibold uppercase tracking-wide text-slate-500">Projects</p>
            <ul className="mt-1.5 space-y-1.5 text-sm text-slate-700 dark:text-slate-300">
              {(result.recommendedProjects || []).map((p, i) => <li key={i} className="flex gap-2"><span className="mt-1.5 h-1 w-1 shrink-0 rounded-full bg-violet-500" />{p}</li>)}
            </ul>
            <p className="mt-4 rounded-lg bg-slate-50 p-3 text-xs leading-relaxed text-slate-600 dark:bg-slate-800/60 dark:text-slate-400">{result.roadmapSummary}</p>
            <Link to="/roadmap" className="btn-secondary mt-4 w-full !py-2 text-xs">Open my learning roadmap <ArrowRight className="h-3.5 w-3.5" /></Link>
          </section>

          <section className="card p-6">
            <h2 className="section-title">Skill breakdown</h2>
            <p className="muted mt-0.5">Updated evidence scores after this assessment.</p>
            <div className="mt-4 max-h-[420px] space-y-3 overflow-y-auto pr-1 thin-scroll">
              {(result.skillBreakdown || [])
                .filter((s) => s.theoryEvidence > 0 || s.practicalEvidence > 0)
                .map((s) => (
                  <div key={s.skillId} className="card-muted p-3">
                    <div className="flex items-center justify-between gap-2">
                      <p className="text-sm font-medium text-slate-800 dark:text-slate-100">{s.name}</p>
                      <StatusChip status={s.status} />
                    </div>
                    <div className="mt-2 grid grid-cols-2 gap-3 text-[11px]">
                      <div>
                        <div className="mb-1 flex justify-between text-slate-500"><span>Theory</span><span className="tabular-nums font-semibold">{s.theoryScore}</span></div>
                        <ProgressBar value={s.theoryScore} className="h-1.5" colorClass="bg-brand-500" />
                      </div>
                      <div>
                        <div className="mb-1 flex justify-between text-slate-500"><span>Practical</span><span className="tabular-nums font-semibold">{s.practicalScore}</span></div>
                        <ProgressBar value={s.practicalScore} className="h-1.5" colorClass="bg-emerald-500" />
                      </div>
                    </div>
                  </div>
                ))}
            </div>
          </section>
        </div>
      </div>
    );
  }

  // ---------------------------------------------------------------- taking view
  if (detail) {
    const summary = detail.summary;
    const isTheory = section === 'THEORY';
    const questions = isTheory ? theory : practical;
    const sectionAnswered = questions.filter((q) => (answers[q.id] ?? '').toString().trim() !== '').length;
    return (
      <div className="space-y-6 animate-fade-in">
        <PageHeader
          icon={ClipboardCheck}
          title={`${titleCase(summary.type)} assessment`}
          subtitle={detail.gradingNote || 'Answer the theory questions and practical tasks. Theory is graded automatically; practical answers are evaluated against rubrics.'}
          badge={<Badge tone={summary.status}>{titleCase(summary.status)}</Badge>}
          actions={
            <button type="button" className="btn-secondary" onClick={() => { setDetail(null); setAnswers({}); loadHistory(); }}>
              <ArrowLeft className="h-4 w-4" /> Back
            </button>
          }
        />

        <div className="card sticky top-[72px] z-10 flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-1 rounded-xl bg-slate-100 p-1 dark:bg-slate-800/70">
            <button type="button" onClick={() => setSection('THEORY')} className={`rounded-lg px-4 py-1.5 text-sm font-medium transition ${isTheory ? 'bg-white text-slate-900 shadow-sm dark:bg-slate-900 dark:text-white' : 'text-slate-600 dark:text-slate-400'}`}>
              Theory · {theory.length}
            </button>
            <button type="button" onClick={() => setSection('PRACTICAL')} className={`rounded-lg px-4 py-1.5 text-sm font-medium transition ${!isTheory ? 'bg-white text-slate-900 shadow-sm dark:bg-slate-900 dark:text-white' : 'text-slate-600 dark:text-slate-400'}`}>
              Practical · {practical.length}
            </button>
          </div>
          <div className="flex flex-1 items-center gap-3 sm:max-w-md">
            <div className="flex-1">
              <div className="mb-1 flex justify-between text-[11px] font-medium text-slate-500">
                <span>Answered overall</span>
                <span className="tabular-nums">{answeredCount}/{total}</span>
              </div>
              <ProgressBar value={total ? (answeredCount / total) * 100 : 0} className="h-2" colorClass="bg-brand-500" />
            </div>
            <button type="button" className="btn-primary shrink-0 !px-3.5 !py-2 text-xs" onClick={submit} disabled={submitting}>
              <Send className="h-3.5 w-3.5" /> {submitting ? 'Submitting…' : 'Submit'}
            </button>
          </div>
        </div>

        {submitError && <Alert tone="error">{submitError}</Alert>}

        {isTheory && (
          <Alert tone="info">
            Each theory question is worth 1 point and is graded by the option you select. Answer every question you can — unanswered questions simply score 0 and never penalise you.
          </Alert>
        )}
        {!isTheory && (
          <Alert tone="info">
            Practical tasks are graded deterministically by rubric keyword coverage (not by AI): cover the key concepts clearly in your own words. Partial credit is awarded per rubric point.
          </Alert>
        )}

        <div className="space-y-4">
          {questions.length === 0 && <EmptyState icon={FileText} title="No questions in this section" description="Switch to the other tab." />}
          {questions.map((q, idx) => {
            const current = answers[q.id] ?? '';
            const num = isTheory ? idx + 1 : theory.length + idx + 1;
            return (
              <article key={q.id} className="card p-5 sm:p-6">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-brand-50 text-xs font-bold text-brand-700 dark:bg-brand-500/15 dark:text-brand-300">Q{num}</span>
                  <Badge>{q.skill}</Badge>
                  <Badge tone={q.difficulty}>{titleCase(q.difficulty)}</Badge>
                  <span className="ml-auto text-xs font-medium text-slate-400">{q.points} {q.points === 1 ? 'point' : 'points'}</span>
                </div>
                <p className="mt-3 text-[15px] font-medium leading-relaxed text-slate-900 dark:text-slate-100">{q.prompt}</p>

                {isTheory ? (
                  <div className="mt-4 grid gap-2" role="radiogroup" aria-label={`Question ${num} options`}>
                    {(q.options || []).map((opt, optIdx) => {
                      const selected = String(current) === String(optIdx);
                      return (
                        <button
                          key={optIdx}
                          type="button"
                          role="radio"
                          aria-checked={selected}
                          onClick={() => setAnswer(q.id, String(optIdx))}
                          className={`flex items-start gap-3 rounded-xl border px-3.5 py-3 text-left text-sm transition ${
                            selected
                              ? 'border-brand-500 bg-brand-50/70 text-slate-900 ring-2 ring-brand-500/20 dark:border-brand-400 dark:bg-brand-500/10 dark:text-white'
                              : 'border-slate-200 bg-white text-slate-700 hover:border-brand-300 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300 dark:hover:border-brand-500/50 dark:hover:bg-slate-800/70'
                          }`}
                        >
                          <span className={`mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full border text-[11px] font-bold ${selected ? 'border-brand-600 bg-brand-600 text-white' : 'border-slate-300 text-slate-500 dark:border-slate-600'}`}>
                            {String.fromCharCode(65 + optIdx)}
                          </span>
                          <span className="leading-relaxed">{opt}</span>
                        </button>
                      );
                    })}
                    {current !== '' && (
                      <button type="button" className="justify-self-start text-xs font-medium text-slate-400 hover:text-slate-600" onClick={() => setAnswer(q.id, '')}>
                        Clear selection
                      </button>
                    )}
                  </div>
                ) : (
                  <div className="mt-4">
                    <label className="label" htmlFor={`practical-${q.id}`}>Your answer</label>
                    <textarea
                      id={`practical-${q.id}`}
                      rows={5}
                      className="input resize-y leading-relaxed"
                      placeholder="Explain your approach, include code or commands where relevant, and mention edge cases you would handle."
                      value={current}
                      onChange={(e) => setAnswer(q.id, e.target.value)}
                    />
                    {(q.rubric || []).length > 0 && (
                      <details className="mt-2.5 rounded-lg bg-slate-50 px-3 py-2 text-xs text-slate-500 dark:bg-slate-800/60 dark:text-slate-400">
                        <summary className="cursor-pointer font-medium text-slate-600 dark:text-slate-300">What a strong answer covers ({q.rubric.length} rubric points)</summary>
                        <ul className="mt-2 grid gap-1 sm:grid-cols-2">
                          {q.rubric.map((r, i) => <li key={i} className="flex gap-1.5"><span>•</span>{r}</li>)}
                        </ul>
                      </details>
                    )}
                  </div>
                )}
              </article>
            );
          })}
        </div>

        <div className="flex flex-col items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900 sm:flex-row">
          <p className="text-sm text-slate-500 dark:text-slate-400">
            {answeredCount === total
              ? 'All questions answered. Submit to record evidence and refresh your roadmap and readiness score.'
              : `${total - answeredCount} question(s) unanswered. You can still submit — unanswered questions score 0.`}
          </p>
          <button type="button" className="btn-primary w-full sm:w-auto" onClick={submit} disabled={submitting}>
            <Send className="h-4 w-4" /> {submitting ? 'Submitting…' : 'Submit assessment'}
          </button>
        </div>
      </div>
    );
  }

  // ---------------------------------------------------------------- overview / history
  const inProgress = history.filter((h) => h.status === 'IN_PROGRESS');
  const completed = history.filter((h) => h.status === 'COMPLETED');
  const hasDiagnostic = completed.some((h) => h.type === 'DIAGNOSTIC');

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        icon={ClipboardCheck}
        title="Skill Assessment"
        subtitle="Diagnostic and final assessments measure both theory and practical ability. Every answer becomes evidence in your Skill Gap Analyzer."
      />

      {error && <Alert tone="error">{error}</Alert>}

      <div className="grid gap-5 lg:grid-cols-3">
        <section className="card relative overflow-hidden p-6 lg:col-span-2">
          <div className="pointer-events-none absolute -right-12 -top-12 h-40 w-40 rounded-full bg-brand-100/70 blur-2xl dark:bg-brand-500/10" />
          <div className="relative flex flex-col gap-5 sm:flex-row sm:items-start sm:justify-between">
            <div className="max-w-xl">
              <span className="chip bg-brand-50 text-brand-700 dark:bg-brand-500/15 dark:text-brand-300"><ClipboardCheck className="h-3.5 w-3.5" /> Diagnostic assessment</span>
              <h2 className="mt-3 text-xl font-bold tracking-tight text-slate-900 dark:text-white">Measure what you know — and what you can do</h2>
              <p className="mt-2 text-sm leading-relaxed text-slate-600 dark:text-slate-400">
                8 theory questions and 8 scenario-based practical tasks across Java fundamentals, OOP, arrays & strings, DSA, SQL, debugging,
                Spring Boot, REST APIs, React and Git. Takes about 20–25 minutes.
              </p>
              <ul className="mt-4 grid gap-2 text-sm text-slate-600 dark:text-slate-400 sm:grid-cols-2">
                {['Theory: 8 multiple-choice questions', 'Practical: 8 rubric-graded tasks', 'Updates skill evidence + roadmap', 'Generates a readiness snapshot'].map((t) => (
                  <li key={t} className="flex items-center gap-2"><CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-500" />{t}</li>
                ))}
              </ul>
              <div className="mt-5 flex flex-wrap gap-2.5">
                <button type="button" className="btn-primary" onClick={() => start('DIAGNOSTIC')} disabled={starting}>
                  {starting ? <RotateCcw className="h-4 w-4 animate-spin" /> : <ClipboardCheck className="h-4 w-4" />}
                  {hasDiagnostic ? 'Retake diagnostic assessment' : 'Start diagnostic assessment'}
                </button>
                <button type="button" className="btn-secondary" onClick={() => start('FINAL')} disabled={starting}>
                  <FileText className="h-4 w-4" /> Start final assessment
                </button>
              </div>
            </div>
            <div className="flex shrink-0 items-center gap-3 sm:flex-col sm:items-center">
              <div className="rounded-xl bg-slate-50 px-4 py-3 text-center dark:bg-slate-800/60">
                <p className="text-2xl font-bold tabular-nums text-slate-900 dark:text-white">{completed.length}</p>
                <p className="text-[11px] text-slate-500">completed</p>
              </div>
              <div className="rounded-xl bg-slate-50 px-4 py-3 text-center dark:bg-slate-800/60">
                <p className="text-2xl font-bold tabular-nums text-slate-900 dark:text-white">{inProgress.length}</p>
                <p className="text-[11px] text-slate-500">in progress</p>
              </div>
            </div>
          </div>
        </section>

        <section className="card p-6">
          <h2 className="section-title flex items-center gap-2"><Clock className="h-4 w-4 text-slate-400" /> How it is graded</h2>
          <ul className="mt-3 space-y-3 text-sm text-slate-600 dark:text-slate-400">
            <li><strong className="font-semibold text-slate-800 dark:text-slate-200">Theory:</strong> each question is worth 1 point and is scored by matching the option you picked to the correct option index.</li>
            <li><strong className="font-semibold text-slate-800 dark:text-slate-200">Practical:</strong> each task has a rubric of key concept groups. A deterministic keyword-coverage check awards partial credit per group — no AI judgement is involved.</li>
            <li><strong className="font-semibold text-slate-800 dark:text-slate-200">Gap:</strong> theory minus practical (when theory is higher) highlights where you know more than you have practised.</li>
          </ul>
        </section>
      </div>

      {inProgress.length > 0 && (
        <section className="card p-6">
          <h2 className="section-title">Resume in progress</h2>
          <div className="mt-4 grid gap-3 sm:grid-cols-2">
            {inProgress.map((a) => (
              <div key={a.id} className="card-muted flex items-center justify-between gap-3 p-4">
                <div>
                  <p className="text-sm font-semibold text-slate-800 dark:text-slate-100">{titleCase(a.type)} assessment</p>
                  <p className="mt-0.5 text-xs text-slate-500">Started {formatDateTime(a.startedAt)} · {a.answeredCount}/{a.questionCount} answered</p>
                </div>
                <button type="button" className="btn-primary !py-2 text-xs" onClick={() => openAssessment(a.id)} disabled={busyId === a.id}>
                  {busyId === a.id ? 'Opening…' : 'Resume'} <ArrowRight className="h-3.5 w-3.5" />
                </button>
              </div>
            ))}
          </div>
        </section>
      )}

      <section className="card overflow-hidden">
        <div className="flex items-center justify-between gap-3 px-6 py-5">
          <div>
            <h2 className="section-title">Assessment history</h2>
            <p className="muted mt-0.5">Completed assessments with their recorded theory and practical scores.</p>
          </div>
          <ListChecks className="h-4 w-4 text-slate-400" />
        </div>
        {loading ? (
          <PageLoader label="Loading assessment history…" />
        ) : completed.length === 0 ? (
          <div className="px-6 pb-6">
            <EmptyState icon={ClipboardCheck} title="No completed assessments yet" description="Your first diagnostic assessment creates the evidence baseline for every other module." action={<button className="btn-primary" onClick={() => start('DIAGNOSTIC')}>Start diagnostic assessment</button>} />
          </div>
        ) : (
          <div className="overflow-x-auto thin-scroll">
            <table className="table-base">
              <thead>
                <tr>
                  <th>Assessment</th>
                  <th>Completed</th>
                  <th>Theory</th>
                  <th>Practical</th>
                  <th>Gap</th>
                  <th>Evidence</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {completed.map((a) => (
                  <tr key={a.id}>
                    <td>
                      <p className="font-semibold text-slate-800 dark:text-slate-100">{titleCase(a.type)}</p>
                      <p className="text-xs text-slate-400">{a.questionCount} questions</p>
                    </td>
                    <td className="whitespace-nowrap text-xs text-slate-500">{formatDateTime(a.completedAt)}</td>
                    <td><span className={`font-semibold tabular-nums ${scoreColor(a.theoryScore)}`}>{a.theoryScore ?? '—'}</span></td>
                    <td><span className={`font-semibold tabular-nums ${scoreColor(a.practicalScore)}`}>{a.practicalScore ?? '—'}</span></td>
                    <td><span className={`font-semibold tabular-nums ${(a.gapScore ?? 0) >= 20 ? 'text-rose-600 dark:text-rose-400' : 'text-slate-600 dark:text-slate-300'}`}>{a.gapScore ?? '—'}</span></td>
                    <td>{a.demo ? <DemoBadge>Demo</DemoBadge> : <span className="text-xs text-slate-500">Live session</span>}</td>
                    <td className="text-right">
                      <button type="button" className="btn-secondary !px-3 !py-1.5 text-xs" onClick={() => openAssessment(a.id)} disabled={busyId === a.id}>
                        View result
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
