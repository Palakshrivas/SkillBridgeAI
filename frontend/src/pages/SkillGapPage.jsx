import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { ArrowRight, BookOpen, Briefcase, ClipboardCheck, Filter, RefreshCw, Search, Sparkles, Target, TrendingDown } from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { Alert, Badge, DemoBadge, EmptyState, PageHeader, PageLoader, ProgressBar, RichText, ScoreRing, StatusChip } from '../components/ui.jsx';
import { formatDateTime, scoreColor, skillStatusLabel, statusClass, titleCase } from '../lib/format.js';

const CHART = { theory: '#6366f1', practical: '#10b981', grid: 'rgba(148,163,184,0.2)', axis: '#94a3b8' };

function SkillTooltip({ active, payload, label }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs shadow-lg dark:border-slate-700 dark:bg-slate-900">
      <p className="mb-1 font-semibold text-slate-700 dark:text-slate-200">{label}</p>
      {payload.map((p) => (
        <p key={p.dataKey} className="flex items-center gap-2 text-slate-600 dark:text-slate-300">
          <span className="h-2 w-2 rounded-full" style={{ background: p.color || p.fill }} />
          {p.name}: <span className="font-semibold tabular-nums">{Math.round(p.value)}</span>
        </p>
      ))}
    </div>
  );
}

const FILTERS = [
  { value: 'ALL', label: 'All skills' },
  { value: 'GAPS', label: 'Theory–practice gaps' },
  { value: 'EVIDENCED', label: 'With evidence' },
  { value: 'NOT_ASSESSED', label: 'Not assessed' },
];

export default function SkillGapPage() {
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [filter, setFilter] = useState('ALL');
  const [query, setQuery] = useState('');
  const [generating, setGenerating] = useState(false);
  const [notice, setNotice] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get('/skill-gap');
      setReport(data);
    } catch (err) {
      setError(errorMessage(err, 'Unable to load your skill gap report.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const regenerateRoadmap = async () => {
    setGenerating(true);
    setNotice('');
    setError('');
    try {
      await api.post('/roadmap/generate', {});
      setNotice('Learning roadmap regenerated from your latest evidence. Open the roadmap to see the updated focus weeks.');
    } catch (err) {
      setError(errorMessage(err, 'Unable to regenerate the roadmap.'));
    } finally {
      setGenerating(false);
    }
  };

  const skills = report?.skills || [];
  const chartData = useMemo(
    () =>
      skills
        .filter((s) => s.theoryEvidence > 0 || s.practicalEvidence > 0)
        .sort((a, b) => b.theoryScore + b.practicalScore - (a.theoryScore + a.practicalScore))
        .map((s) => ({ name: s.name, theory: s.theoryScore, practical: s.practicalScore })),
    [skills],
  );

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return skills.filter((s) => {
      if (q && !s.name.toLowerCase().includes(q) && !(s.category || '').toLowerCase().includes(q)) return false;
      if (filter === 'GAPS') return s.status === 'GAP' || s.gap > 0;
      if (filter === 'EVIDENCED') return s.theoryEvidence > 0 || s.practicalEvidence > 0;
      if (filter === 'NOT_ASSESSED') return s.theoryEvidence === 0 && s.practicalEvidence === 0;
      return true;
    });
  }, [skills, filter, query]);

  if (loading) return <PageLoader label="Computing your theory-to-practice gaps…" />;

  if (error && !report) {
    return (
      <div className="space-y-4">
        <Alert tone="error" title="Could not load the Skill Gap Analyzer">{error}</Alert>
        <button className="btn-primary" onClick={load}><RefreshCw className="h-4 w-4" /> Retry</button>
      </div>
    );
  }

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        icon={Target}
        title="Skill Gap Analyzer"
        subtitle="Core innovation 1 — compares your evidenced theory against your evidenced practical ability for every skill, and turns the gaps into action."
        badge={<Badge>Evidence count: {report?.evidenceCount ?? 0}</Badge>}
        actions={
          <>
            <button type="button" className="btn-secondary" onClick={load}><RefreshCw className="h-4 w-4" /> Refresh</button>
            <Link to="/assessment" className="btn-primary"><ClipboardCheck className="h-4 w-4" /> Take assessment</Link>
          </>
        }
      />

      {(error || notice) && <Alert tone={error ? 'error' : 'success'}>{error || notice}</Alert>}

      {!report?.hasEvidence ? (
        <EmptyState
          icon={Target}
          title="Your gap analysis starts with real evidence"
          description="No activities have been recorded yet, so every skill is intentionally shown as “Not assessed”. Take the diagnostic assessment — or complete a project, simulation or code review — and this page will calculate theory, practical and gap scores for you."
          action={<Link to="/assessment" className="btn-primary"><ClipboardCheck className="h-4 w-4" /> Start diagnostic assessment</Link>}
        />
      ) : (
        <>
          {/* Score summary */}
          <div className="grid gap-5 lg:grid-cols-4">
            <section className="card flex flex-col items-center justify-center p-6">
              <ScoreRing value={report.overallTheory} size={124} stroke={11} />
              <p className="mt-3 text-sm font-semibold text-slate-800 dark:text-slate-100">Overall theory</p>
              <p className="mt-0.5 text-center text-xs text-slate-500 dark:text-slate-400">Average of evidenced theory scores</p>
            </section>
            <section className="card flex flex-col items-center justify-center p-6">
              <ScoreRing value={report.overallPractical} size={124} stroke={11} />
              <p className="mt-3 text-sm font-semibold text-slate-800 dark:text-slate-100">Overall practical</p>
              <p className="mt-0.5 text-center text-xs text-slate-500 dark:text-slate-400">Average of evidenced practical scores</p>
            </section>
            <section className="card flex flex-col items-center justify-center p-6">
              <ScoreRing
                value={report.theoryToPracticeGap}
                size={124}
                stroke={11}
                colorClass={report.theoryToPracticeGap >= 20 ? 'stroke-rose-500' : 'stroke-emerald-500'}
              />
              <p className="mt-3 text-sm font-semibold text-slate-800 dark:text-slate-100">Theory → practice gap</p>
              <p className="mt-0.5 text-center text-xs text-slate-500 dark:text-slate-400">
                {report.theoryToPracticeGap >= 20 ? 'You know more than you have practised yet' : 'Theory and practice are well aligned'}
              </p>
            </section>
            <section className="card p-6">
              <h2 className="section-title flex items-center gap-2">
                <Sparkles className="h-4 w-4 text-brand-500" /> Skill gap narrative
                {report.narrativeDemo && <DemoBadge>Demo engine</DemoBadge>}
              </h2>
              <div className="mt-3 max-h-56 overflow-y-auto pr-1 text-slate-700 thin-scroll dark:text-slate-300">
                <RichText text={report.narrative} />
              </div>
              <button type="button" className="btn-secondary mt-4 w-full !py-2 text-xs" onClick={regenerateRoadmap} disabled={generating}>
                <RefreshCw className={`h-3.5 w-3.5 ${generating ? 'animate-spin' : ''}`} /> Regenerate roadmap from gaps
              </button>
              <p className="mt-1.5 text-center text-[11px] text-slate-400">Gap = max(0, theory − practical). Skills without evidence are excluded from averages.</p>
            </section>
          </div>

          {/* Chart + priorities */}
          <div className="grid gap-5 xl:grid-cols-3">
            <section className="card p-6 xl:col-span-2">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h2 className="section-title">Theory vs practical across evidenced skills</h2>
                  <p className="muted mt-0.5">A tall indigo bar with a short green bar is a theory–practice gap worth closing.</p>
                </div>
                <div className="flex items-center gap-3 text-xs text-slate-500">
                  <span className="flex items-center gap-1.5"><span className="h-2.5 w-2.5 rounded-sm bg-brand-500" /> Theory</span>
                  <span className="flex items-center gap-1.5"><span className="h-2.5 w-2.5 rounded-sm bg-emerald-500" /> Practical</span>
                </div>
              </div>
              {chartData.length === 0 ? (
                <EmptyState className="mt-5" icon={Target} title="No evidence yet" description="Complete an assessment or practical activity to populate this chart." />
              ) : (
                <div style={{ height: Math.max(280, chartData.length * 44 + 70) }} className="mt-5 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={chartData} layout="vertical" margin={{ top: 4, right: 16, left: 8, bottom: 0 }} barGap={3}>
                      <CartesianGrid strokeDasharray="3 3" stroke={CHART.grid} horizontal={false} />
                      <XAxis type="number" domain={[0, 100]} tick={{ fontSize: 11, fill: CHART.axis }} />
                      <YAxis type="category" dataKey="name" width={158} tick={{ fontSize: 11, fill: CHART.axis }} />
                      <Tooltip content={<SkillTooltip />} cursor={{ fill: 'rgba(99,102,241,0.06)' }} />
                      <Legend wrapperStyle={{ fontSize: 12 }} />
                      <Bar dataKey="theory" name="Theory" fill={CHART.theory} radius={[0, 5, 5, 0]} maxBarSize={11} />
                      <Bar dataKey="practical" name="Practical" fill={CHART.practical} radius={[0, 5, 5, 0]} maxBarSize={11} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              )}
            </section>

            <section className="card p-6">
              <h2 className="section-title flex items-center gap-2"><TrendingDown className="h-4 w-4 text-rose-500" /> Priorities</h2>
              <ol className="mt-3 space-y-2.5">
                {(report.priorities || []).map((p, i) => (
                  <li key={i} className="flex gap-2.5 text-sm text-slate-700 dark:text-slate-300">
                    <span className="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-brand-50 text-[11px] font-bold text-brand-700 dark:bg-brand-500/15 dark:text-brand-300">{i + 1}</span>
                    <span className="leading-relaxed">{p}</span>
                  </li>
                ))}
                {(report.priorities || []).length === 0 && <li className="muted">No priorities yet.</li>}
              </ol>

              <h3 className="mt-6 text-xs font-semibold uppercase tracking-wide text-slate-500">Weakest evidenced skills</h3>
              <div className="mt-2 space-y-2.5">
                {(report.weakest || []).map((s) => (
                  <div key={s.skillId} className="card-muted p-3">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-sm font-medium text-slate-800 dark:text-slate-100">{s.name}</span>
                      <StatusChip status={s.status} />
                    </div>
                    <div className="mt-2 flex items-center gap-3 text-[11px] text-slate-500">
                      <span>Theory <strong className="tabular-nums text-slate-700 dark:text-slate-200">{s.theoryScore}</strong></span>
                      <span>Practical <strong className="tabular-nums text-slate-700 dark:text-slate-200">{s.practicalScore}</strong></span>
                      <span className="ml-auto">Gap <strong className={`tabular-nums ${s.gap > 0 ? 'text-rose-600 dark:text-rose-400' : 'text-emerald-600'}`}>{s.gap}</strong></span>
                    </div>
                  </div>
                ))}
              </div>
            </section>
          </div>

          {/* Recommendations */}
          <div className="grid gap-5 lg:grid-cols-3">
            <section className="card p-6">
              <h2 className="section-title flex items-center gap-2"><BookOpen className="h-4 w-4 text-brand-500" /> Recommended exercises</h2>
              <ul className="mt-3 space-y-2 text-sm text-slate-700 dark:text-slate-300">
                {(report.recommendedExercises || []).map((e, i) => (
                  <li key={i} className="flex gap-2.5"><span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-brand-500" /><span className="leading-relaxed">{e}</span></li>
                ))}
              </ul>
              <Link to="/roadmap" className="link mt-4 inline-flex items-center gap-1 text-xs">Open learning roadmap <ArrowRight className="h-3 w-3" /></Link>
            </section>
            <section className="card p-6">
              <h2 className="section-title flex items-center gap-2"><Briefcase className="h-4 w-4 text-violet-500" /> Recommended projects</h2>
              <ul className="mt-3 space-y-2 text-sm text-slate-700 dark:text-slate-300">
                {(report.recommendedProjects || []).map((e, i) => (
                  <li key={i} className="flex gap-2.5"><span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-violet-500" /><span className="leading-relaxed">{e}</span></li>
                ))}
              </ul>
              <Link to="/project-engine" className="link mt-4 inline-flex items-center gap-1 text-xs">Start a project in the Project Engine <ArrowRight className="h-3 w-3" /></Link>
            </section>
            <section className="card p-6">
              <h2 className="section-title">Missing industry skills</h2>
              <p className="muted mt-0.5">Industry-relevant skills with no evidence recorded yet.</p>
              <div className="mt-3 flex flex-wrap gap-1.5">
                {(report.missingIndustrySkills || []).length ? (
                  report.missingIndustrySkills.map((s) => <Badge key={s} tone="NOT_ASSESSED">{s}</Badge>)
                ) : (
                  <span className="text-sm text-emerald-600 dark:text-emerald-400">Every industry skill in the catalogue has some evidence.</span>
                )}
              </div>
              <p className="mt-4 text-[11px] text-slate-400">Generated {formatDateTime(report.generatedAt)}</p>
            </section>
          </div>

          {/* Full skills table */}
          <section className="card overflow-hidden">
            <div className="flex flex-col gap-3 border-b border-slate-100 px-6 py-5 dark:border-slate-800 lg:flex-row lg:items-center lg:justify-between">
              <div>
                <h2 className="section-title">All skills</h2>
                <p className="muted mt-0.5">Every catalogue skill with its evidenced scores, evidence counts and status.</p>
              </div>
              <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
                <div className="relative">
                  <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                  <input className="input !py-2 pl-9 text-sm" placeholder="Search skills…" value={query} onChange={(e) => setQuery(e.target.value)} aria-label="Search skills" />
                </div>
                <div className="flex items-center gap-1.5 rounded-xl bg-slate-100 p-1 dark:bg-slate-800/70">
                  <Filter className="ml-1.5 h-3.5 w-3.5 text-slate-400" />
                  {FILTERS.map((f) => (
                    <button
                      key={f.value}
                      type="button"
                      onClick={() => setFilter(f.value)}
                      className={`rounded-lg px-2.5 py-1.5 text-xs font-medium transition ${filter === f.value ? 'bg-white text-slate-900 shadow-sm dark:bg-slate-900 dark:text-white' : 'text-slate-600 hover:text-slate-900 dark:text-slate-400'}`}
                    >
                      {f.label}
                    </button>
                  ))}
                </div>
              </div>
            </div>
            <div className="overflow-x-auto thin-scroll">
              <table className="table-base">
                <thead>
                  <tr>
                    <th>Skill</th>
                    <th>Theory</th>
                    <th>Practical</th>
                    <th>Gap</th>
                    <th>Evidence</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.map((s) => (
                    <tr key={s.skillId}>
                      <td>
                        <p className="font-semibold text-slate-800 dark:text-slate-100">{s.name}</p>
                        <p className="text-xs text-slate-400">{titleCase(s.category)}</p>
                      </td>
                      <td className="min-w-[130px]">
                        <ProgressBar value={s.theoryScore} className="h-1.5" colorClass="bg-brand-500" showLabel />
                        <p className="mt-1 text-[11px] text-slate-400">{s.theoryEvidence} theory {s.theoryEvidence === 1 ? 'record' : 'records'}</p>
                      </td>
                      <td className="min-w-[130px]">
                        <ProgressBar value={s.practicalScore} className="h-1.5" colorClass="bg-emerald-500" showLabel />
                        <p className="mt-1 text-[11px] text-slate-400">{s.practicalEvidence} practical {s.practicalEvidence === 1 ? 'record' : 'records'}</p>
                      </td>
                      <td>
                        {s.theoryEvidence === 0 && s.practicalEvidence === 0 ? (
                          <span className="text-slate-400">—</span>
                        ) : (
                          <span className={`font-semibold tabular-nums ${s.gap > 0 ? 'text-rose-600 dark:text-rose-400' : 'text-emerald-600 dark:text-emerald-400'}`}>{s.gap > 0 ? `+${s.gap}` : s.gap}</span>
                        )}
                      </td>
                      <td className="whitespace-nowrap text-xs text-slate-500">{s.theoryEvidence + s.practicalEvidence}</td>
                      <td>
                        <span className={`chip ${statusClass(s.status)}`} title={skillStatusLabel(s.status)}>{skillStatusLabel(s.status)}</span>
                      </td>
                    </tr>
                  ))}
                  {filtered.length === 0 && (
                    <tr>
                      <td colSpan={6} className="!py-10 text-center text-sm text-slate-500">No skills match this filter.</td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
            <div className="border-t border-slate-100 px-6 py-3 text-[11px] text-slate-400 dark:border-slate-800">
              Scores are incremental averages of recorded evidence. <strong>Strong</strong> ≥ 70 practical with low gap · <strong>Proficient</strong> ≥ 70 theory with low gap ·{' '}
              <strong>Developing</strong> 50–69 · <strong>Gap</strong> theory exceeds practice by ≥ 20 · <strong>Weak</strong> below 50 practical.
            </div>
          </section>
        </>
      )}
    </div>
  );
}
