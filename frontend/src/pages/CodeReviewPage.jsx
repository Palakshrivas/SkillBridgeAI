import { useCallback, useEffect, useState } from 'react';
import {
  AlertCircle,
  AlertTriangle,
  ArrowLeft,
  CheckCircle2,
  Cpu,
  FileSearch,
  History,
  Info,
  RefreshCw,
  ShieldAlert,
  Sparkles,
  Wand2,
} from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { usePlatform } from '../context/PlatformContext.jsx';
import CodeEditor, { CodeBlock } from '../components/CodeEditor.jsx';
import { Alert, Badge, DemoBadge, EmptyState, PageHeader, PageLoader, ProgressBar, RichText, ScoreRing } from '../components/ui.jsx';
import { formatDateTime, relativeTime, scoreBarColor, titleCase } from '../lib/format.js';

const LANGUAGES = [
  { value: 'java', label: 'Java' },
  { value: 'python', label: 'Python' },
  { value: 'javascript', label: 'JavaScript' },
  { value: 'cpp', label: 'C++' },
];

const SAMPLE_CODE = `public class OrderService {\n    private final Map<String, Double> prices = new HashMap<>();\n\n    public double calculateTotal(List<String> items, String coupon) {\n        double total = 0;\n        for (String item : items) {\n            if (prices.containsKey(item)) {\n                total += prices.get(item);\n            }\n        }\n        if (coupon == "SAVE10") {\n            total = total - total * 0.10;\n        }\n        return total;\n    }\n}\n`;

const SEVERITY_ORDER = { CRITICAL: 0, HIGH: 1, MEDIUM: 2, LOW: 3 };

function severityTone(sev) {
  const s = String(sev || '').toUpperCase();
  if (s === 'CRITICAL') return 'bg-rose-100 text-rose-800 dark:bg-rose-500/20 dark:text-rose-200';
  if (s === 'HIGH') return 'bg-rose-50 text-rose-700 dark:bg-rose-500/15 dark:text-rose-300';
  if (s === 'MEDIUM') return 'bg-amber-50 text-amber-700 dark:bg-amber-500/15 dark:text-amber-300';
  return 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300';
}

function SeverityIcon({ severity }) {
  const s = String(severity || '').toUpperCase();
  if (s === 'CRITICAL' || s === 'HIGH') return <AlertCircle className="h-4 w-4 shrink-0 text-rose-500" />;
  if (s === 'MEDIUM') return <AlertTriangle className="h-4 w-4 shrink-0 text-amber-500" />;
  return <Info className="h-4 w-4 shrink-0 text-slate-400" />;
}

export default function CodeReviewPage() {
  const { aiLive } = usePlatform();
  const [tab, setTab] = useState('new');
  const [history, setHistory] = useState([]);
  const [historyLoading, setHistoryLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const [form, setForm] = useState({ title: '', language: 'java', context: '', code: SAMPLE_CODE });
  const [reviewing, setReviewing] = useState(false);
  const [formError, setFormError] = useState('');
  const [review, setReview] = useState(null);
  const [loadingId, setLoadingId] = useState(null);
  const [severityFilter, setSeverityFilter] = useState('ALL');

  const loadHistory = useCallback(async () => {
    setHistoryLoading(true);
    try {
      const { data } = await api.get('/code-reviews');
      setHistory(data || []);
    } catch (err) {
      setError(errorMessage(err, 'Unable to load code review history.'));
    } finally {
      setHistoryLoading(false);
    }
  }, []);

  useEffect(() => {
    loadHistory();
  }, [loadHistory]);

  const submitReview = async (e) => {
    e.preventDefault();
    setFormError('');
    setNotice('');
    if (!form.title.trim()) {
      setFormError('Give this review a title.');
      return;
    }
    if (!form.code.trim()) {
      setFormError('Paste the code you want reviewed.');
      return;
    }
    setReviewing(true);
    try {
      const { data } = await api.post('/code-reviews', {
        title: form.title.trim(),
        language: form.language,
        code: form.code,
        context: form.context.trim(),
      });
      setReview(data);
      setSeverityFilter('ALL');
      setNotice(data.notice || 'Review complete. This review was recorded as practical evidence for Clean Code & Review.');
      loadHistory();
      window.scrollTo({ top: 0, behavior: 'smooth' });
    } catch (err) {
      setFormError(errorMessage(err, 'Unable to review the code. Please try again.'));
    } finally {
      setReviewing(false);
    }
  };

  const openReview = async (id) => {
    setLoadingId(id);
    setError('');
    setNotice('');
    setFormError('');
    setSeverityFilter('ALL');
    try {
      const { data } = await api.get(`/code-reviews/${id}`);
      setReview(data);
      setTab('new');
      window.scrollTo({ top: 0, behavior: 'smooth' });
    } catch (err) {
      setError(errorMessage(err, 'Unable to open the review.'));
    } finally {
      setLoadingId(null);
    }
  };

  const newReview = () => {
    setReview(null);
    setNotice('');
    setFormError('');
    setTab('new');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  // ------------------------------------------------------------------ result view
  if (review) {
    const metrics = [
      { label: 'Correctness', value: review.correctnessScore },
      { label: 'Readability', value: review.readabilityScore },
      { label: 'Naming', value: review.namingScore },
      { label: 'Error handling', value: review.errorHandlingScore },
      { label: 'Structure', value: review.structureScore },
      { label: 'Performance', value: review.performanceScore },
      { label: 'Security', value: review.securityScore },
    ];
    const findings = [...(review.findings || [])].sort((a, b) => (SEVERITY_ORDER[a.severity] ?? 9) - (SEVERITY_ORDER[b.severity] ?? 9));
    const filtered = findings.filter((f) => severityFilter === 'ALL' || f.severity === severityFilter);
    const counts = findings.reduce((acc, f) => {
      const k = String(f.severity || 'LOW').toUpperCase();
      acc[k] = (acc[k] || 0) + 1;
      return acc;
    }, {});
    const aiFindings = findings.filter((f) => f.source === 'AI').length;

    return (
      <div className="space-y-5 animate-fade-in">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <button type="button" className="btn-secondary !py-2 text-xs" onClick={newReview}>
            <ArrowLeft className="h-4 w-4" /> Back
          </button>
          <div className="flex flex-wrap items-center gap-2">
            <Badge>{LANGUAGES.find((l) => l.value === review.language)?.label || review.language}</Badge>
            {review.demo && <DemoBadge>Demo AI off</DemoBadge>}
            {review.aiGenerated ? <Badge tone="STRONG"><Sparkles className="h-3 w-3" /> AI-assisted review</Badge> : null}
            <span className="text-xs text-slate-400">{formatDateTime(review.createdAt)}</span>
          </div>
        </div>

        <PageHeader
          icon={FileSearch}
          title={review.title}
          subtitle="Rule-based static analysis always runs locally on the server. Live AI suggestions are merged in only when an AI provider is configured."
          actions={<button type="button" className="btn-primary" onClick={newReview}><Wand2 className="h-4 w-4" /> New review</button>}
        />

        {notice && <Alert tone="info">{notice}</Alert>}

        <div className="grid gap-5 lg:grid-cols-3">
          <section className="card flex flex-col items-center justify-center p-6">
            <ScoreRing value={review.overallScore} size={148} stroke={12} />
            <p className="mt-3 text-sm font-semibold text-slate-800 dark:text-slate-100">Overall code quality</p>
            <p className="mt-0.5 text-center text-xs text-slate-500 dark:text-slate-400">Average of the seven rule-based dimensions below</p>
            <div className="mt-4 flex flex-wrap justify-center gap-1.5">
              {Object.entries(counts).map(([sev, n]) => (
                <span key={sev} className={`chip ${severityTone(sev)}`}>{n} {titleCase(sev)}</span>
              ))}
              {findings.length === 0 && <span className="chip bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300">No findings</span>}
            </div>
          </section>

          <section className="card p-6 lg:col-span-2">
            <h2 className="section-title">Dimension scores</h2>
            <p className="muted mt-0.5">Computed deterministically from the static rule engine (0–100).</p>
            <div className="mt-5 grid gap-x-8 gap-y-4 sm:grid-cols-2">
              {metrics.map((m) => (
                <div key={m.label}>
                  <div className="mb-1.5 flex items-center justify-between text-sm">
                    <span className="font-medium text-slate-700 dark:text-slate-300">{m.label}</span>
                    <span className="font-semibold tabular-nums text-slate-800 dark:text-slate-100">{m.value}</span>
                  </div>
                  <ProgressBar value={m.value} className="h-2" colorClass={scoreBarColor(m.value)} />
                </div>
              ))}
            </div>
          </section>
        </div>

        <Alert tone={review.demo ? 'warning' : 'info'} title={review.demo ? 'Demo mode — no live AI was used for narrative or AI findings' : 'AI-assisted review'}>
          {review.demo
            ? `The scores and findings come from the deterministic rule engine${aiFindings ? ` plus ${aiFindings} suggestion(s)` : ''}. Any summary or recommendations were generated locally by the demo engine, not by an LLM. Configure AI_API_KEY on the backend for live AI review comments.`
            : `Static rule findings were merged with suggestions from the configured AI provider. Automated tests were still not executed on the server.`}
        </Alert>

        {/* Automated tests status */}
        <section className="card flex flex-col gap-3 p-5 sm:flex-row sm:items-start">
          <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-slate-100 text-slate-500 dark:bg-slate-800 dark:text-slate-300"><Cpu className="h-5 w-5" /></span>
          <div className="min-w-0 flex-1">
            <div className="flex flex-wrap items-center gap-2">
              <h2 className="text-sm font-semibold text-slate-900 dark:text-white">Automated tests</h2>
              <span className="chip bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300">{titleCase(review.automatedTestStatus || 'NOT_RUN')}</span>
            </div>
            <p className="mt-1 text-sm leading-relaxed text-slate-600 dark:text-slate-400">
              {review.automatedTestDetails || 'SkillBridge did not execute automated tests for this snippet, so no test-pass claims are made.'}
            </p>
          </div>
        </section>

        <div className="grid gap-5 lg:grid-cols-3">
          <section className="card p-6 lg:col-span-2">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <h2 className="section-title flex items-center gap-2"><ShieldAlert className="h-4 w-4 text-rose-500" /> Findings ({findings.length})</h2>
                <p className="muted mt-0.5">Each finding is tagged with its source: rule engine or live AI.</p>
              </div>
              <div className="flex flex-wrap gap-1.5">
                {['ALL', 'CRITICAL', 'HIGH', 'MEDIUM', 'LOW'].filter((s) => s === 'ALL' || counts[s]).map((s) => (
                  <button
                    key={s}
                    type="button"
                    onClick={() => setSeverityFilter(s)}
                    className={`rounded-full px-3 py-1 text-xs font-semibold transition ${severityFilter === s ? 'bg-brand-600 text-white' : 'bg-slate-100 text-slate-600 hover:bg-slate-200 dark:bg-slate-800 dark:text-slate-300 dark:hover:bg-slate-700'}`}
                  >
                    {s === 'ALL' ? `All (${findings.length})` : `${titleCase(s)} (${counts[s]})`}
                  </button>
                ))}
              </div>
            </div>

            {filtered.length === 0 ? (
              <div className="mt-5 rounded-xl border border-emerald-200 bg-emerald-50/60 p-5 text-sm text-emerald-800 dark:border-emerald-500/30 dark:bg-emerald-500/10 dark:text-emerald-200">
                <CheckCircle2 className="mr-1.5 inline h-4 w-4" /> No findings in this category.
              </div>
            ) : (
              <ul className="mt-4 space-y-3">
                {filtered.map((f, i) => (
                  <li key={i} className="rounded-xl border border-slate-200 bg-white p-4 dark:border-slate-700 dark:bg-slate-900">
                    <div className="flex flex-wrap items-center gap-2">
                      <SeverityIcon severity={f.severity} />
                      <span className={`chip ${severityTone(f.severity)}`}>{titleCase(f.severity)}</span>
                      <Badge>{f.category}</Badge>
                      {f.line > 0 && <span className="text-xs font-medium text-slate-500 dark:text-slate-400">Line {f.line}</span>}
                      <span className={`chip ml-auto ${f.source === 'AI' ? 'bg-violet-50 text-violet-700 dark:bg-violet-500/15 dark:text-violet-300' : 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300'}`}>
                        {f.source === 'AI' ? 'Live AI' : 'Static rule engine'}
                      </span>
                    </div>
                    <p className="mt-2.5 text-sm font-medium text-slate-800 dark:text-slate-100">{f.message}</p>
                    {f.suggestion && <p className="mt-1.5 rounded-lg bg-slate-50 px-3 py-2 text-sm leading-relaxed text-slate-600 dark:bg-slate-800/60 dark:text-slate-400"><strong className="font-semibold text-slate-700 dark:text-slate-200">Suggestion:</strong> {f.suggestion}</p>}
                  </li>
                ))}
              </ul>
            )}
          </section>

          <div className="space-y-5">
            <section className="card p-6">
              <h2 className="section-title flex items-center gap-2"><Sparkles className="h-4 w-4 text-brand-500" /> Summary {review.demo && <DemoBadge>Demo text</DemoBadge>}</h2>
              <div className="mt-3"><RichText text={review.summary} className="text-slate-600 dark:text-slate-400" /></div>
            </section>
            {(review.strengths || []).length > 0 && (
              <section className="card p-6">
                <h2 className="section-title flex items-center gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-500" /> Strengths</h2>
                <ul className="mt-3 space-y-2 text-sm text-slate-700 dark:text-slate-300">
                  {review.strengths.map((s, i) => <li key={i} className="flex gap-2"><span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-emerald-500" /><span className="leading-relaxed">{s}</span></li>)}
                </ul>
              </section>
            )}
            {(review.recommendations || []).length > 0 && (
              <section className="card p-6">
                <h2 className="section-title flex items-center gap-2"><Wand2 className="h-4 w-4 text-violet-500" /> Recommendations</h2>
                <ul className="mt-3 space-y-2 text-sm text-slate-700 dark:text-slate-300">
                  {review.recommendations.map((s, i) => <li key={i} className="flex gap-2"><span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-violet-500" /><span className="leading-relaxed">{s}</span></li>)}
                </ul>
              </section>
            )}
          </div>
        </div>

        <section className="card p-6">
          <h2 className="section-title">Reviewed code</h2>
          <p className="muted mt-0.5">{review.sourceCode?.split('\n').length || 0} lines · {LANGUAGES.find((l) => l.value === review.language)?.label || review.language}</p>
          <div className="mt-4"><CodeBlock code={review.sourceCode} language={review.language} /></div>
        </section>
      </div>
    );
  }

  // ------------------------------------------------------------------ form / history view
  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        icon={FileSearch}
        title="Code Review"
        subtitle="Paste a snippet and get a structured review: rule-based static analysis always runs, and live AI suggestions are added when configured. Automated tests are never claimed unless actually run."
        badge={aiLive ? <Badge tone="STRONG">Live AI available</Badge> : <DemoBadge>Demo mode · rule engine only</DemoBadge>}
      />

      {error && <Alert tone="error">{error}</Alert>}
      {!aiLive && (
        <Alert tone="warning" title="Demo mode — deterministic rule engine, no live LLM">
          Static checks (naming, risky string comparison, empty catches, console outputs, magic numbers, long methods, resource handling and more) always run. Summary
          and recommendations are written by the local demo engine and labelled as demo. Configure <code className="font-mono">AI_API_KEY</code> for live AI review comments.
        </Alert>
      )}

      <div className="flex flex-wrap items-center gap-2 border-b border-slate-200 dark:border-slate-800">
        {[
          { value: 'new', label: 'New review', icon: Wand2 },
          { value: 'history', label: 'Review history', icon: History, count: history.length },
        ].map((t) => (
          <button
            key={t.value}
            type="button"
            onClick={() => setTab(t.value)}
            className={`-mb-px flex items-center gap-2 border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
              tab === t.value ? 'border-brand-600 text-brand-700 dark:text-brand-300' : 'border-transparent text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
            }`}
          >
            <t.icon className="h-4 w-4" /> {t.label}
            {t.count !== undefined && <span className="rounded-full bg-slate-100 px-1.5 py-0.5 text-[11px] font-semibold text-slate-600 dark:bg-slate-800 dark:text-slate-300">{t.count}</span>}
          </button>
        ))}
      </div>

      {tab === 'new' && (
        <form onSubmit={submitReview} className="grid gap-5 lg:grid-cols-12">
          <section className="card space-y-4 p-6 lg:col-span-4">
            <div>
              <label className="label" htmlFor="cr-title">Review title *</label>
              <input id="cr-title" className="input" maxLength={200} placeholder="e.g. OrderService pricing logic" value={form.title} onChange={(e) => setForm((f) => ({ ...f, title: e.target.value }))} />
            </div>
            <div>
              <label className="label" htmlFor="cr-language">Language</label>
              <select id="cr-language" className="input" value={form.language} onChange={(e) => setForm((f) => ({ ...f, language: e.target.value }))}>
                {LANGUAGES.map((l) => <option key={l.value} value={l.value}>{l.label}</option>)}
              </select>
            </div>
            <div>
              <label className="label" htmlFor="cr-context">Context (optional)</label>
              <textarea id="cr-context" rows={4} maxLength={2000} className="input resize-y" placeholder="What is this code supposed to do? Any constraints or areas you want me to focus on?" value={form.context} onChange={(e) => setForm((f) => ({ ...f, context: e.target.value }))} />
            </div>
            <Alert tone="info">
              <strong>Grading is rule-based.</strong> Findings are deterministic checks on the code text; each review records practical evidence for <strong>Clean Code &amp; Review</strong>.
            </Alert>
            <p className="text-xs leading-relaxed text-slate-400">
              Do not paste secrets, API keys or proprietary code you are not allowed to share. A live AI provider (if configured) receives the code snippet on the server.
            </p>
          </section>

          <section className="card overflow-hidden p-6 lg:col-span-8">
            <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
              <div>
                <h2 className="section-title">Code to review</h2>
                <p className="muted mt-0.5">A sample with deliberate issues is pre-filled so you can try a review immediately.</p>
              </div>
              <button type="button" className="btn-ghost !px-2.5 !py-1.5 text-xs" onClick={() => setForm((f) => ({ ...f, code: SAMPLE_CODE }))}>
                <RefreshCw className="h-3.5 w-3.5" /> Load sample
              </button>
            </div>
            {formError && <Alert tone="error" className="mb-3">{formError}</Alert>}
            <CodeEditor value={form.code} onChange={(v) => setForm((f) => ({ ...f, code: v }))} language={form.language} minHeight={420} maxHeight={620} ariaLabel="Code to review" />
            <div className="mt-4 flex flex-col-reverse items-center justify-between gap-3 sm:flex-row">
              <p className="text-xs text-slate-400">{form.code.split('\n').length} lines · max 40,000 characters</p>
              <button type="submit" className="btn-primary w-full sm:w-auto" disabled={reviewing}>
                {reviewing ? <RefreshCw className="h-4 w-4 animate-spin" /> : <FileSearch className="h-4 w-4" />}
                {reviewing ? 'Running review…' : 'Review code'}
              </button>
            </div>
          </section>
        </form>
      )}

      {tab === 'history' && (
        <section className="card overflow-hidden">
          {historyLoading ? (
            <PageLoader label="Loading review history…" />
          ) : history.length === 0 ? (
            <div className="p-6">
              <EmptyState icon={FileSearch} title="No code reviews yet" description="Submit a snippet in the New review tab. Each stored review shows its overall score and whether AI was involved." action={<button type="button" className="btn-primary" onClick={() => setTab('new')}>Review code</button>} />
            </div>
          ) : (
            <div className="overflow-x-auto thin-scroll">
              <table className="table-base">
                <thead>
                  <tr>
                    <th>Review</th>
                    <th>Language</th>
                    <th>Overall score</th>
                    <th>Engine</th>
                    <th>Created</th>
                    <th />
                  </tr>
                </thead>
                <tbody>
                  {history.map((r) => (
                    <tr key={r.id}>
                      <td>
                        <p className="font-semibold text-slate-800 dark:text-slate-100">{r.title}</p>
                        <p className="text-[11px] text-slate-400">#{r.id}</p>
                      </td>
                      <td className="text-xs uppercase text-slate-500">{r.language}</td>
                      <td className="font-semibold tabular-nums">{r.overallScore}</td>
                      <td>
                        <div className="flex items-center gap-1.5">
                          {r.aiGenerated ? <Badge tone="STRONG">AI-assisted</Badge> : <Badge>Rule engine</Badge>}
                          {r.demo && <DemoBadge>Demo</DemoBadge>}
                        </div>
                      </td>
                      <td className="whitespace-nowrap text-xs text-slate-500" title={formatDateTime(r.createdAt)}>{relativeTime(r.createdAt)}</td>
                      <td className="text-right">
                        <button type="button" className="btn-secondary !px-3 !py-1.5 text-xs" onClick={() => openReview(r.id)} disabled={loadingId === r.id}>
                          {loadingId === r.id ? 'Opening…' : 'Open review'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </div>
  );
}
