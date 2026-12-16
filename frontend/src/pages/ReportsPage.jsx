import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Area,
  AreaChart,
  CartesianGrid,
  PolarAngleAxis,
  PolarGrid,
  PolarRadiusAxis,
  Radar,
  RadarChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import {
  ArrowRight,
  BarChart3,
  CheckCircle2,
  FilePlus2,
  FileText,
  Lightbulb,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  Target,
  TrendingUp,
} from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { Alert, Badge, EmptyState, PageHeader, PageLoader, ProgressBar, ScoreRing, StatCard, StatusChip, Tabs } from '../components/ui.jsx';
import { formatDateTime, readinessLevelStyle, scoreColor, titleCase } from '../lib/format.js';

const CHART = { brand: '#6366f1', violet: '#8b5cf6', grid: 'rgba(148,163,184,0.2)', axis: '#94a3b8' };

const DIMENSION_LABELS = {
  coding: 'Coding ability',
  problemSolving: 'Problem solving',
  projectDevelopment: 'Project development',
  debugging: 'Debugging',
  databaseApi: 'Database & API',
  workflow: 'Workflow & Git',
  communication: 'Communication',
};

function SimpleTooltip({ active, payload, label }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs shadow-lg dark:border-slate-700 dark:bg-slate-900">
      {label && <p className="mb-1 font-semibold text-slate-700 dark:text-slate-200">{label}</p>}
      {payload.map((p) => (
        <p key={p.dataKey || p.name} className="flex items-center gap-2 text-slate-600 dark:text-slate-300">
          <span className="h-2 w-2 rounded-full" style={{ background: p.color || p.fill }} />
          {p.name}: <span className="font-semibold tabular-nums">{typeof p.value === 'number' ? Math.round(p.value * 10) / 10 : p.value}</span>
        </p>
      ))}
    </div>
  );
}

export default function ReportsPage() {
  const [readiness, setReadiness] = useState(null);
  const [reports, setReports] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [generating, setGenerating] = useState(false);
  const [label, setLabel] = useState('');
  const [selectedId, setSelectedId] = useState(null);
  const [tab, setTab] = useState('overview');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [r, p] = await Promise.all([api.get('/readiness'), api.get('/progress/reports')]);
      setReadiness(r.data);
      setReports(p.data || []);
      if (p.data?.length && !selectedId) setSelectedId(p.data[0].id);
    } catch (err) {
      setError(errorMessage(err, 'Unable to load progress reports.'));
    } finally {
      setLoading(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const generate = async (e) => {
    e.preventDefault();
    setGenerating(true);
    setError('');
    setNotice('');
    try {
      const { data } = await api.post('/progress/reports', { label: label.trim() || null });
      setReports((list) => [data, ...list]);
      setSelectedId(data.id);
      setLabel('');
      setTab('reports');
      setNotice('Progress report snapshot generated. It captures your readiness dimensions and skill scores at this moment.');
    } catch (err) {
      setError(errorMessage(err, 'Unable to generate a report.'));
    } finally {
      setGenerating(false);
    }
  };

  if (loading) return <PageLoader label="Loading readiness and progress reports…" />;

  const selected = reports.find((r) => r.id === selectedId) || reports[0] || null;
  const radarData = (readiness?.dimensions || []).map((d) => ({ dimension: d.label.split(' ')[0], score: d.score, full: 100 }));
  const historyData = (readiness?.history || []).map((h) => ({ label: h.label, score: h.score }));
  const dims = readiness?.dimensions || [];

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        icon={BarChart3}
        title="Progress Reports"
        subtitle="Industry readiness is a weighted score across seven evidence dimensions. Generate snapshots to track how your readiness changes as you learn and build."
        actions={<button type="button" className="btn-secondary" onClick={load}><RefreshCw className="h-4 w-4" /> Refresh</button>}
      />

      {error && <Alert tone="error">{error}</Alert>}
      {notice && <Alert tone="success">{notice}</Alert>}

      {!readiness?.hasEvidence ? (
        <EmptyState
          icon={TrendingUp}
          title="No evidence yet — your readiness score starts at 0"
          description="Readiness is computed only from recorded evidence: assessments, accepted coding runs, evaluated projects, completed simulations and code reviews. Take the diagnostic assessment to begin."
          action={<Link to="/assessment" className="btn-primary">Take diagnostic assessment</Link>}
        />
      ) : (
        <>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard
              label="Overall readiness"
              value={<span className={scoreColor(readiness.overall)}>{readiness.overall}<span className="text-base font-semibold text-slate-400">/100</span></span>}
              sub={<span className={`chip mt-1 ${readinessLevelStyle(readiness.level)}`}>{readiness.level}</span>}
              icon={ShieldCheck}
              tone="violet"
            />
            <StatCard label="Dimensions with evidence" value={`${dims.filter((d) => d.evidenceCount > 0).length}/${dims.length}`} sub="Un-evidenced dimensions contribute 0" icon={Target} tone="brand" />
            <StatCard label="Strongest dimension" value={[...dims].sort((a, b) => b.score - a.score)[0]?.label || '—'} sub={[...dims].sort((a, b) => b.score - a.score)[0] ? `${[...dims].sort((a, b) => b.score - a.score)[0].score}/100` : ''} icon={CheckCircle2} tone="emerald" />
            <StatCard label="Report snapshots" value={reports.length} sub={selected ? `Latest ${formatDateTime(selected.generatedAt)}` : 'Generate your first snapshot'} icon={FileText} tone="amber" />
          </div>

          <div className="grid gap-5 xl:grid-cols-3">
            <section className="card flex flex-col items-center p-6">
              <h2 className="section-title self-start">Readiness score</h2>
              <p className="muted mt-0.5 self-start">Weighted average of the seven dimensions.</p>
              <div className="mt-5">
                <ScoreRing value={readiness.overall} size={160} stroke={13} />
              </div>
              <span className={`chip mt-4 ${readinessLevelStyle(readiness.level)}`}>{readiness.level}</span>
              <p className="mt-2 text-center text-xs leading-relaxed text-slate-500 dark:text-slate-400">
                Levels: Not assessed · Beginner (&lt;30) · Emerging (30–49) · Developing (50–69) · Job Ready (70–84) · Industry Ready (85+)
              </p>
              <div className="mt-5 h-52 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <RadarChart data={radarData} outerRadius="72%">
                    <PolarGrid stroke={CHART.grid} />
                    <PolarAngleAxis dataKey="dimension" tick={{ fontSize: 10, fill: CHART.axis }} />
                    <PolarRadiusAxis domain={[0, 100]} tick={false} axisLine={false} />
                    <Radar name="Score" dataKey="score" stroke={CHART.violet} fill={CHART.violet} fillOpacity={0.28} />
                    <Tooltip content={<SimpleTooltip />} />
                  </RadarChart>
                </ResponsiveContainer>
              </div>
            </section>

            <section className="card p-6 xl:col-span-2">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h2 className="section-title">Dimension breakdown</h2>
                  <p className="muted mt-0.5">Each dimension shows its weight, score, the evidence behind it and how many evidence points exist.</p>
                </div>
                <Link to="/skill-gap" className="link text-xs whitespace-nowrap">Open Skill Gap Analyzer <ArrowRight className="inline h-3 w-3" /></Link>
              </div>
              <div className="mt-5 space-y-4">
                {dims.map((d) => (
                  <div key={d.key} className="rounded-xl border border-slate-200 bg-white p-4 dark:border-slate-700 dark:bg-slate-900">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-2">
                        <span className="text-sm font-semibold text-slate-800 dark:text-slate-100">{d.label}</span>
                        <Badge>weight {Math.round(d.weight * 100)}%</Badge>
                        {d.evidenceCount === 0 && <Badge tone="NOT_ASSESSED">No evidence</Badge>}
                      </div>
                      <span className={`text-sm font-bold tabular-nums ${scoreColor(d.score)}`}>{d.score}<span className="text-xs font-medium text-slate-400">/100</span></span>
                    </div>
                    <div className="mt-2.5"><ProgressBar value={d.score} className="h-2" /></div>
                    <div className="mt-2 flex items-start justify-between gap-3 text-[11px] text-slate-500 dark:text-slate-400">
                      <span className="leading-relaxed">{d.evidenceSummary}</span>
                      <span className="shrink-0 whitespace-nowrap">{d.evidenceCount} evidence {d.evidenceCount === 1 ? 'point' : 'points'}</span>
                    </div>
                  </div>
                ))}
              </div>
            </section>
          </div>

          <div className="grid gap-5 lg:grid-cols-3">
            <section className="card p-6 lg:col-span-2">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <h2 className="section-title">Readiness history</h2>
                  <p className="muted mt-0.5">Trend across your assessments and generated report snapshots.</p>
                </div>
                <TrendingUp className="h-4 w-4 text-slate-400" />
              </div>
              {historyData.length === 0 ? (
                <EmptyState className="mt-4 !border-0 !py-8" icon={TrendingUp} title="No history points yet" description="Generate a report snapshot to record your first readiness point." />
              ) : (
                <div className="mt-4 h-64 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <AreaChart data={historyData} margin={{ top: 8, right: 12, left: -18, bottom: 0 }}>
                      <defs>
                        <linearGradient id="historyFill" x1="0" y1="0" x2="0" y2="1">
                          <stop offset="0%" stopColor={CHART.brand} stopOpacity={0.35} />
                          <stop offset="100%" stopColor={CHART.brand} stopOpacity={0.02} />
                        </linearGradient>
                      </defs>
                      <CartesianGrid strokeDasharray="3 3" stroke={CHART.grid} vertical={false} />
                      <XAxis dataKey="label" tick={{ fontSize: 10, fill: CHART.axis }} interval="preserveStartEnd" tickFormatter={(v) => (v.length > 18 ? `${v.slice(0, 17)}…` : v)} />
                      <YAxis domain={[0, 100]} tick={{ fontSize: 11, fill: CHART.axis }} />
                      <Tooltip content={<SimpleTooltip />} />
                      <Area type="monotone" dataKey="score" name="Readiness" stroke={CHART.brand} strokeWidth={2.5} fill="url(#historyFill)" dot={{ r: 3 }} />
                    </AreaChart>
                  </ResponsiveContainer>
                </div>
              )}
            </section>

            <section className="card p-6">
              <h2 className="section-title flex items-center gap-2"><Sparkles className="h-4 w-4 text-brand-500" /> Snapshot generator</h2>
              <p className="mt-2 text-sm leading-relaxed text-slate-600 dark:text-slate-400">
                Save a dated report of your current readiness, dimension scores, strengths, weaknesses and recommended actions. Sharing it with a mentor or recruiter is up to you.
              </p>
              <form onSubmit={generate} className="mt-4 space-y-3">
                <div>
                  <label className="label" htmlFor="report-label">Label (optional)</label>
                  <input id="report-label" className="input" maxLength={120} placeholder={`e.g. ${new Date().toLocaleDateString(undefined, { month: 'short', year: 'numeric' })} check-in`} value={label} onChange={(e) => setLabel(e.target.value)} />
                </div>
                <button type="submit" className="btn-primary w-full" disabled={generating}>
                  {generating ? <RefreshCw className="h-4 w-4 animate-spin" /> : <FilePlus2 className="h-4 w-4" />}
                  {generating ? 'Generating…' : 'Generate report snapshot'}
                </button>
              </form>
              {readiness.generatedAt && <p className="mt-3 text-[11px] text-slate-400">Readiness computed {formatDateTime(readiness.generatedAt)}</p>}
            </section>
          </div>

          <div className="grid gap-5 lg:grid-cols-3">
            <section className="card p-6">
              <h2 className="section-title flex items-center gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-500" /> Strengths</h2>
              <ul className="mt-3 space-y-2 text-sm text-slate-700 dark:text-slate-300">
                {(readiness.strengths || []).length ? readiness.strengths.map((s, i) => <li key={i} className="flex gap-2"><span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-emerald-500" /><span className="leading-relaxed">{s}</span></li>) : <li className="muted">Not enough evidence yet.</li>}
              </ul>
            </section>
            <section className="card p-6">
              <h2 className="section-title flex items-center gap-2"><Target className="h-4 w-4 text-rose-500" /> Weaknesses</h2>
              <ul className="mt-3 space-y-2 text-sm text-slate-700 dark:text-slate-300">
                {(readiness.weaknesses || []).length ? readiness.weaknesses.map((s, i) => <li key={i} className="flex gap-2"><span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-rose-500" /><span className="leading-relaxed">{s}</span></li>) : <li className="muted">No weaknesses identified from current evidence.</li>}
              </ul>
            </section>
            <section className="card p-6">
              <h2 className="section-title flex items-center gap-2"><Lightbulb className="h-4 w-4 text-amber-500" /> Recommended actions</h2>
              <ul className="mt-3 space-y-2 text-sm text-slate-700 dark:text-slate-300">
                {(readiness.recommendedActions || []).map((s, i) => <li key={i} className="flex gap-2"><span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-amber-500" /><span className="leading-relaxed">{s}</span></li>)}
              </ul>
            </section>
          </div>
        </>
      )}

      {/* Saved reports */}
      <section className="space-y-4">
        <h2 className="text-lg font-bold tracking-tight text-slate-900 dark:text-white">Saved report snapshots ({reports.length})</h2>
        {reports.length === 0 ? (
          <EmptyState icon={FileText} title="No report snapshots yet" description="Use the snapshot generator above to save a dated record of your readiness." />
        ) : (
          <div className="grid gap-5 lg:grid-cols-12">
            <div className="space-y-2.5 lg:col-span-4">
              {reports.map((r) => (
                <button
                  key={r.id}
                  type="button"
                  onClick={() => setSelectedId(r.id)}
                  className={`w-full rounded-2xl border p-4 text-left transition ${
                    selected?.id === r.id
                      ? 'border-brand-400 bg-brand-50/60 ring-2 ring-brand-500/20 dark:border-brand-500/50 dark:bg-brand-500/10'
                      : 'border-slate-200 bg-white hover:border-brand-300 dark:border-slate-700 dark:bg-slate-900 dark:hover:border-brand-500/40'
                  }`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <p className="truncate text-sm font-semibold text-slate-800 dark:text-slate-100">{r.periodLabel}</p>
                    <span className={`text-base font-bold tabular-nums ${scoreColor(r.readinessScore)}`}>{r.readinessScore}</span>
                  </div>
                  <p className="mt-1 text-[11px] text-slate-400">{formatDateTime(r.generatedAt)}</p>
                </button>
              ))}
            </div>
            {selected && (
              <div className="card p-6 lg:col-span-8">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <h3 className="text-lg font-bold tracking-tight text-slate-900 dark:text-white">{selected.periodLabel}</h3>
                    <p className="mt-0.5 text-xs text-slate-400">Snapshot taken {formatDateTime(selected.generatedAt)}</p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Badge tone={selected.readinessScore >= 80 ? 'STRONG' : selected.readinessScore >= 65 ? 'PROFICIENT' : selected.readinessScore >= 50 ? 'DEVELOPING' : selected.readinessScore >= 35 ? 'WEAK' : 'GAP'}>
                      Readiness {selected.readinessScore}
                    </Badge>
                  </div>
                </div>

                <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
                  {[
                    ['Coding', selected.codingScore],
                    ['Problem solving', selected.problemSolvingScore],
                    ['Project development', selected.projectScore],
                    ['Debugging', selected.debuggingScore],
                    ['Database & API', selected.databaseApiScore],
                    ['Workflow', selected.workflowScore],
                    ['Communication', selected.communicationScore],
                  ].map(([l, v]) => (
                    <div key={l} className="card-muted p-3.5">
                      <p className="text-[11px] font-medium uppercase tracking-wide text-slate-500 dark:text-slate-400">{l}</p>
                      <p className={`mt-1 text-xl font-bold tabular-nums ${scoreColor(v)}`}>{v}</p>
                      <div className="mt-2"><ProgressBar value={v} className="h-1.5" /></div>
                    </div>
                  ))}
                </div>

                <div className="mt-6 grid gap-5 md:grid-cols-2">
                  <div>
                    <h4 className="text-xs font-semibold uppercase tracking-wide text-emerald-600 dark:text-emerald-400">Strengths</h4>
                    <ul className="mt-2 space-y-1.5 text-sm text-slate-700 dark:text-slate-300">
                      {(selected.strengths || []).map((s, i) => <li key={i} className="flex gap-2"><span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-emerald-500" /><span>{s}</span></li>)}
                      {(selected.strengths || []).length === 0 && <li className="muted">None recorded.</li>}
                    </ul>
                  </div>
                  <div>
                    <h4 className="text-xs font-semibold uppercase tracking-wide text-rose-600 dark:text-rose-400">Weaknesses</h4>
                    <ul className="mt-2 space-y-1.5 text-sm text-slate-700 dark:text-slate-300">
                      {(selected.weaknesses || []).map((s, i) => <li key={i} className="flex gap-2"><span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-rose-500" /><span>{s}</span></li>)}
                      {(selected.weaknesses || []).length === 0 && <li className="muted">None recorded.</li>}
                    </ul>
                  </div>
                </div>

                {(selected.recommendedActions || []).length > 0 && (
                  <div className="mt-5">
                    <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Recommended actions</h4>
                    <ol className="mt-2 space-y-1.5 text-sm text-slate-700 dark:text-slate-300">
                      {selected.recommendedActions.map((a, i) => (
                        <li key={i} className="flex gap-2.5"><span className="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-brand-50 text-[10px] font-bold text-brand-700 dark:bg-brand-500/15 dark:text-brand-300">{i + 1}</span><span className="leading-relaxed">{a}</span></li>
                      ))}
                    </ol>
                  </div>
                )}

                {selected.skillSnapshot && Object.keys(selected.skillSnapshot).length > 0 && (
                  <div className="mt-5">
                    <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Skill snapshot</h4>
                    <div className="mt-2 grid gap-x-6 gap-y-2 sm:grid-cols-2">
                      {Object.entries(selected.skillSnapshot).sort((a, b) => b[1] - a[1]).map(([name, score]) => (
                        <div key={name} className="flex items-center justify-between gap-3 text-sm">
                          <span className="truncate text-slate-600 dark:text-slate-400">{name}</span>
                          <span className={`shrink-0 font-semibold tabular-nums ${scoreColor(score)}`}>{score}</span>
                        </div>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            )}
          </div>
        )}
      </section>
    </div>
  );
}
