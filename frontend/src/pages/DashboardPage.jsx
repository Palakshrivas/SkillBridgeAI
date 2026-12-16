import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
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
  Bot,
  Briefcase,
  CheckCircle2,
  ClipboardCheck,
  Code2,
  Flame,
  Gauge,
  LayoutDashboard,
  ListChecks,
  RefreshCw,
  Sparkles,
  Target,
  TrendingUp,
} from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { useAuth } from '../context/AuthContext.jsx';
import { usePlatform } from '../context/PlatformContext.jsx';
import { Alert, Badge, DemoBadge, EmptyState, PageHeader, PageLoader, ProgressBar, ScoreRing, StatCard } from '../components/ui.jsx';
import { formatDateTime, readinessLevelStyle, relativeTime, scoreColor, skillStatusLabel, statusClass, titleCase } from '../lib/format.js';

const CHART = {
  theory: '#6366f1',
  practical: '#10b981',
  readiness: '#8b5cf6',
  grid: 'rgba(148,163,184,0.2)',
  axis: '#94a3b8',
};

function mapLink(link) {
  if (!link) return '/';
  if (link.startsWith('/skill-assessment')) return link.replace('/skill-assessment', '/assessment');
  if (link.startsWith('/ai-mentor')) return link.replace('/ai-mentor', '/mentor');
  return link;
}

function ChartTooltip({ active, payload, label }) {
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

export default function DashboardPage() {
  const { user } = useAuth();
  const { aiLive, judge0Configured } = usePlatform();
  const navigate = useNavigate();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [refreshing, setRefreshing] = useState(false);

  const load = useCallback(async (background = false) => {
    if (background) setRefreshing(true);
    else setLoading(true);
    setError('');
    try {
      const res = await api.get('/dashboard');
      setData(res.data);
    } catch (err) {
      setError(errorMessage(err, 'Unable to load your dashboard.'));
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  if (loading) return <PageLoader label="Assembling your evidence-based dashboard…" />;
  if (error) {
    return (
      <div className="space-y-4">
        <Alert tone="error" title="Could not load dashboard">{error}</Alert>
        <button className="btn-primary" onClick={() => load()}><RefreshCw className="h-4 w-4" /> Retry</button>
      </div>
    );
  }
  if (!data) return null;

  const firstName = (data.studentName || user?.fullName || 'there').split(' ')[0];
  const readiness = data.readiness;
  const assessedSkills = (data.skills || []).filter((s) => s.theoryEvidence > 0 || s.practicalEvidence > 0);
  const skillChart = [...assessedSkills]
    .sort((a, b) => b.practicalEvidence + b.theoryEvidence - (a.practicalEvidence + a.theoryEvidence))
    .slice(0, 8)
    .map((s) => ({ name: s.name.replace(' & ', ' & '), theory: s.theoryScore, practical: s.practicalScore }));
  const readinessChart = (readiness?.dimensions || []).map((d) => ({ dimension: d.label.length > 16 ? d.label.split(' ')[0] : d.label, score: d.score, full: 100 }));
  const historyChart = (data.progressHistory || []).map((p) => ({
    label: p.label,
    theory: p.theory,
    practical: p.practical,
    readiness: p.readiness,
  }));
  const codingChart = data.codingActivity || [];
  const core = data.core || {};
  const projectProgress = data.projectProgress || {};
  const next = data.nextActivity;

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        icon={LayoutDashboard}
        title={`Welcome back, ${firstName}`}
        subtitle={`Last updated ${formatDateTime(data.generatedAt)}. Every number below is computed from activities recorded on the platform.`}
        badge={data.demoAccount ? <DemoBadge>Demo account · seeded data</DemoBadge> : null}
        actions={
          <>
            <button type="button" className="btn-secondary" onClick={() => load(true)} disabled={refreshing}>
              <RefreshCw className={`h-4 w-4 ${refreshing ? 'animate-spin' : ''}`} /> Refresh
            </button>
            <Link to="/assessment" className="btn-primary">
              <ClipboardCheck className="h-4 w-4" /> {data.assessed ? 'Take another assessment' : 'Take diagnostic assessment'}
            </Link>
          </>
        }
      />

      {data.demoAccount && (
        <Alert tone="warning" title="This is a demo account">
          The Demo Student journey (B.Tech CSE, Java Full Stack Developer goal) was seeded by deterministic demo engines.
          Project evaluation, code review and mentor samples are flagged as demo data; the coding submission was <strong>not executed</strong> because Judge0
          is {judge0Configured ? 'configured' : 'not configured in this environment'}, so it adds no skill evidence.
        </Alert>
      )}

      {!data.assessed && (
        <div className="overflow-hidden rounded-2xl bg-gradient-to-br from-brand-600 via-brand-700 to-violet-700 p-6 text-white shadow-glow sm:p-8">
          <div className="flex flex-col gap-6 lg:flex-row lg:items-center lg:justify-between">
            <div className="max-w-2xl">
              <span className="chip bg-white/15 text-white ring-1 ring-inset ring-white/20">
                <Sparkles className="h-3.5 w-3.5" /> Start here
              </span>
              <h2 className="mt-3 text-2xl font-bold tracking-tight">No evidence yet — and that is intentional.</h2>
              <p className="mt-2 text-sm leading-relaxed text-brand-50/90">
                SkillBridge never invents scores. Take the {next?.category === 'Assessment' ? 'diagnostic assessment' : 'assessment'} to measure your
                theory and practical skills across Java, DSA, SQL, debugging, REST APIs, Spring Boot, React and Git. Your Skill Gap Analyzer,
                roadmap and readiness score unlock from there.
              </p>
              <div className="mt-5 flex flex-wrap gap-2.5">
                <Link to="/assessment" className="btn bg-white text-brand-700 hover:bg-brand-50">
                  Take diagnostic assessment <ArrowRight className="h-4 w-4" />
                </Link>
                <Link to="/roadmap" className="btn bg-white/10 text-white ring-1 ring-inset ring-white/25 hover:bg-white/20">
                  View learning roadmap
                </Link>
              </div>
            </div>
            <ol className="grid shrink-0 gap-2.5 text-sm sm:grid-cols-1">
              {[
                'Assessment records theory + practical evidence',
                'Skill Gap Analyzer ranks your weakest evidenced skills',
                'Roadmap + projects turn practice into verified readiness',
              ].map((step, i) => (
                <li key={step} className="flex items-center gap-3 rounded-xl bg-white/10 px-4 py-2.5 ring-1 ring-inset ring-white/15">
                  <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-white text-xs font-bold text-brand-700">{i + 1}</span>
                  {step}
                </li>
              ))}
            </ol>
          </div>
        </div>
      )}

      {/* Top stats */}
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          label="Overall skill score"
          value={data.assessed ? `${data.overallSkillScore}` : '—'}
          sub={data.assessed ? `Theory ${data.overallTheory} · Practical ${data.overallPractical}` : 'No assessment evidence yet'}
          icon={Gauge}
          tone="brand"
        />
        <StatCard
          label="Theory → practice gap"
          value={data.assessed ? `${data.gap}` : '—'}
          sub={data.assessed ? (data.gap >= 20 ? 'You know more than you have practised — prioritise hands-on work.' : 'Theory and practice are reasonably aligned.') : 'Appears after your first assessment'}
          icon={Target}
          tone={data.assessed && data.gap >= 20 ? 'rose' : 'emerald'}
        />
        <StatCard
          label="Industry readiness"
          value={<span className={scoreColor(readiness?.overall)}>{readiness?.overall ?? 0}<span className="text-base font-semibold text-slate-400">/100</span></span>}
          sub={<span className={`chip mt-1 ${readinessLevelStyle(readiness?.level)}`}>{readiness?.level || 'Not assessed'}</span>}
          icon={TrendingUp}
          tone="violet"
        />
        <StatCard
          label="Learning streak"
          value={`${data.learningStreak} ${data.learningStreak === 1 ? 'day' : 'days'}`}
          sub={`${core.assessmentsCompleted ?? 0} assessment(s) · ${core.simulationsCompleted ?? 0} simulation(s) completed`}
          icon={Flame}
          tone="amber"
        />
      </div>

      <div className="grid gap-5 xl:grid-cols-3">
        {/* Readiness overview */}
        <section className="card p-6">
          <div className="flex items-start justify-between gap-3">
            <div>
              <h2 className="section-title">Industry readiness</h2>
              <p className="muted mt-0.5">Weighted score across 7 evidence dimensions.</p>
            </div>
            <Link to="/reports" className="link text-xs whitespace-nowrap">Reports <ArrowRight className="inline h-3 w-3" /></Link>
          </div>
          <div className="mt-5 flex items-center gap-5">
            <ScoreRing value={readiness?.overall ?? 0} size={128} stroke={11} label={Math.round(readiness?.overall ?? 0)} sublabel="of 100" />
            <div className="min-w-0 flex-1">
              <span className={`chip ${readinessLevelStyle(readiness?.level)}`}>{readiness?.level || 'Not assessed'}</span>
              <p className="mt-2.5 text-xs leading-relaxed text-slate-500 dark:text-slate-400">
                {readiness?.hasEvidence
                  ? 'Derived from your assessments, project evaluations, simulations, code reviews and coding submissions.'
                  : 'Complete an assessment or project to generate your first readiness score.'}
              </p>
              <Link to="/reports" className="btn-secondary mt-3 w-full !py-2 text-xs">Open progress reports</Link>
            </div>
          </div>
          <div className="mt-6 space-y-3">
            {(readiness?.dimensions || []).map((d) => (
              <div key={d.key}>
                <div className="mb-1 flex items-center justify-between gap-3 text-xs">
                  <span className="font-medium text-slate-700 dark:text-slate-300">{d.label}</span>
                  <span className="tabular-nums text-slate-500 dark:text-slate-400">
                    {d.score} <span className="text-slate-400">· w {Math.round(d.weight * 100)}%</span>
                  </span>
                </div>
                <ProgressBar value={d.score} className="h-1.5" />
              </div>
            ))}
          </div>
        </section>

        {/* Skill profile chart */}
        <section className="card p-6 xl:col-span-2">
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div>
              <h2 className="section-title">Theory vs practical by skill</h2>
              <p className="muted mt-0.5">Scores are 0–100 per skill, averaged from recorded evidence only.</p>
            </div>
            <Link to="/skill-gap" className="link text-xs whitespace-nowrap">Skill Gap Analyzer <ArrowRight className="inline h-3 w-3" /></Link>
          </div>
          {skillChart.length === 0 ? (
            <EmptyState
              className="mt-5 !py-10"
              icon={Target}
              title="No skill evidence yet"
              description="Complete the diagnostic assessment to see your theory and practical scores side by side."
              action={<Link to="/assessment" className="btn-primary">Start diagnostic assessment</Link>}
            />
          ) : (
            <>
              <div className="mt-5 h-72 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={skillChart} margin={{ top: 8, right: 8, left: -18, bottom: 0 }} barGap={4}>
                    <CartesianGrid strokeDasharray="3 3" stroke={CHART.grid} vertical={false} />
                    <XAxis dataKey="name" tick={{ fontSize: 10, fill: CHART.axis }} interval={0} tickFormatter={(v) => (v.length > 14 ? `${v.slice(0, 13)}…` : v)} angle={-18} textAnchor="end" height={54} />
                    <YAxis domain={[0, 100]} tick={{ fontSize: 11, fill: CHART.axis }} />
                    <Tooltip content={<ChartTooltip />} cursor={{ fill: 'rgba(99,102,241,0.06)' }} />
                    <Legend wrapperStyle={{ fontSize: 12 }} />
                    <Bar dataKey="theory" name="Theory" fill={CHART.theory} radius={[5, 5, 0, 0]} maxBarSize={26} />
                    <Bar dataKey="practical" name="Practical" fill={CHART.practical} radius={[5, 5, 0, 0]} maxBarSize={26} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
              <div className="mt-4 grid gap-3 sm:grid-cols-2">
                <div className="card-muted p-4">
                  <p className="text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">Strongest evidenced skills</p>
                  <div className="mt-2.5 flex flex-wrap gap-1.5">
                    {(data.strongest || []).length === 0 && <span className="muted">Not enough evidence yet.</span>}
                    {(data.strongest || []).map((s) => (
                      <span key={s.skillId} className={`chip ${statusClass(s.status)}`} title={`Practical ${s.practicalScore} · Theory ${s.theoryScore}`}>
                        {s.name} · {Math.round(s.practicalScore)}
                      </span>
                    ))}
                  </div>
                </div>
                <div className="card-muted p-4">
                  <p className="text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">Weakest evidenced skills</p>
                  <div className="mt-2.5 flex flex-wrap gap-1.5">
                    {(data.weakest || []).length === 0 && <span className="muted">Not enough evidence yet.</span>}
                    {(data.weakest || []).map((s) => (
                      <span key={s.skillId} className={`chip ${statusClass(s.status)}`} title={skillStatusLabel(s.status)}>
                        {s.name} · {Math.round(s.practicalScore)}
                      </span>
                    ))}
                  </div>
                </div>
              </div>
            </>
          )}
        </section>
      </div>

      <div className="grid gap-5 xl:grid-cols-3">
        {/* Next activity */}
        <section className="card relative overflow-hidden p-6">
          <div className="pointer-events-none absolute -right-10 -top-10 h-36 w-36 rounded-full bg-brand-100/70 blur-2xl dark:bg-brand-500/10" />
          <div className="relative">
            <p className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-brand-600 dark:text-brand-300">
              <Sparkles className="h-3.5 w-3.5" /> Recommended next step
            </p>
            {next ? (
              <>
                <h3 className="mt-2.5 text-lg font-bold tracking-tight text-slate-900 dark:text-white">{next.title}</h3>
                <p className="mt-1.5 text-sm leading-relaxed text-slate-600 dark:text-slate-400">{next.description}</p>
                <p className="mt-3 rounded-lg bg-slate-50 px-3 py-2 text-xs text-slate-500 dark:bg-slate-800/60 dark:text-slate-400">
                  <strong className="font-semibold text-slate-700 dark:text-slate-200">Why:</strong> {next.reason}
                </p>
                <div className="mt-4 flex items-center gap-2">
                  <button type="button" className="btn-primary" onClick={() => navigate(mapLink(next.link))}>
                    Continue <ArrowRight className="h-4 w-4" />
                  </button>
                  <Badge>{next.category}</Badge>
                </div>
              </>
            ) : (
              <p className="mt-3 muted">You are all caught up. Explore the Coding Lab or start a new project.</p>
            )}

            <div className="mt-6 border-t border-slate-100 pt-4 dark:border-slate-800">
              <div className="mb-1.5 flex items-center justify-between text-xs">
                <span className="flex items-center gap-1.5 font-medium text-slate-700 dark:text-slate-300"><ListChecks className="h-3.5 w-3.5" /> Roadmap progress</span>
                <span className="tabular-nums text-slate-500">{data.activitiesCompleted}/{data.activitiesTotal || 0} activities</span>
              </div>
              <ProgressBar value={data.roadmapProgress} showLabel />
              <Link to="/roadmap" className="link mt-2 inline-block text-xs">Open learning roadmap →</Link>
            </div>
          </div>
        </section>

        {/* Readiness radar */}
        <section className="card p-6">
          <div className="flex items-start justify-between gap-3">
            <div>
              <h2 className="section-title">Readiness dimensions</h2>
              <p className="muted mt-0.5">Shape of your current evidence profile.</p>
            </div>
            <Target className="h-4 w-4 text-slate-400" />
          </div>
          <div className="mt-2 h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <RadarChart data={readinessChart} outerRadius="72%">
                <PolarGrid stroke={CHART.grid} />
                <PolarAngleAxis dataKey="dimension" tick={{ fontSize: 10, fill: CHART.axis }} />
                <PolarRadiusAxis domain={[0, 100]} tick={false} axisLine={false} />
                <Radar name="Score" dataKey="score" stroke={CHART.readiness} fill={CHART.readiness} fillOpacity={0.28} />
                <Tooltip content={<ChartTooltip />} />
              </RadarChart>
            </ResponsiveContainer>
          </div>
        </section>

        {/* Progress history */}
        <section className="card p-6">
          <div className="flex items-start justify-between gap-3">
            <div>
              <h2 className="section-title">Progress over time</h2>
              <p className="muted mt-0.5">Readiness snapshots and theory/practical scores.</p>
            </div>
            <BarChart3 className="h-4 w-4 text-slate-400" />
          </div>
          {historyChart.length === 0 ? (
            <EmptyState className="mt-4 !border-0 !py-8" icon={TrendingUp} title="No snapshots yet" description="Progress points appear after assessments and report snapshots." />
          ) : (
            <div className="mt-3 h-64 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={historyChart} margin={{ top: 8, right: 8, left: -22, bottom: 0 }}>
                  <defs>
                    <linearGradient id="dashReady" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="0%" stopColor={CHART.readiness} stopOpacity={0.35} />
                      <stop offset="100%" stopColor={CHART.readiness} stopOpacity={0.02} />
                    </linearGradient>
                  </defs>
                  <CartesianGrid strokeDasharray="3 3" stroke={CHART.grid} vertical={false} />
                  <XAxis dataKey="label" tick={{ fontSize: 10, fill: CHART.axis }} />
                  <YAxis domain={[0, 100]} tick={{ fontSize: 11, fill: CHART.axis }} />
                  <Tooltip content={<ChartTooltip />} />
                  <Legend wrapperStyle={{ fontSize: 12 }} />
                  <Area type="monotone" dataKey="readiness" name="Readiness" stroke={CHART.readiness} strokeWidth={2} fill="url(#dashReady)" connectNulls />
                  <Area type="monotone" dataKey="practical" name="Practical" stroke={CHART.practical} strokeWidth={1.5} fillOpacity={0} connectNulls />
                  <Area type="monotone" dataKey="theory" name="Theory" stroke={CHART.theory} strokeWidth={1.5} strokeDasharray="4 3" fillOpacity={0} connectNulls />
                </AreaChart>
              </ResponsiveContainer>
            </div>
          )}
        </section>
      </div>

      {/* Core modules & coding */}
      <div className="grid gap-5 lg:grid-cols-2">
        <section className="card p-6">
          <div className="flex items-start justify-between gap-3">
            <div>
              <h2 className="section-title">Core module activity</h2>
              <p className="muted mt-0.5">Only real platform activity is counted — demo mode submissions are excluded from evidence.</p>
            </div>
            <Code2 className="h-4 w-4 text-slate-400" />
          </div>
          <div className="mt-5 grid grid-cols-2 gap-3 sm:grid-cols-3">
            {[
              { label: 'Assessments completed', value: core.assessmentsCompleted ?? 0, to: '/assessment', icon: ClipboardCheck },
              { label: 'Coding challenges solved', value: `${core.codingAccepted ?? 0}/${core.codingAttempts ?? 0}`, to: '/coding-lab', icon: Code2, sub: 'accepted / attempts' },
              { label: 'Mentor conversations', value: core.mentorConversations ?? 0, to: '/mentor', icon: Bot },
              { label: 'Projects generated', value: core.projectsGenerated ?? 0, to: '/project-engine', icon: Briefcase },
              { label: 'Projects evaluated', value: core.projectsEvaluated ?? 0, to: '/project-engine', icon: CheckCircle2 },
              { label: 'Code reviews', value: core.codeReviews ?? 0, to: '/code-review', icon: Sparkles },
              { label: 'Simulations completed', value: core.simulationsCompleted ?? 0, to: '/simulator', icon: ListChecks },
              { label: 'Theory–practice gap', value: core.hasAssessment ? `${core.theoryToPracticeGap ?? 0}` : '—', to: '/skill-gap', icon: Target },
              { label: 'Projects in progress', value: projectProgress.inProgress ?? 0, to: '/project-engine', icon: Briefcase },
            ].map((item) => (
              <Link key={item.label} to={item.to} className="card-muted group flex flex-col justify-between p-3.5 transition hover:border-brand-300 hover:bg-brand-50/40 dark:hover:border-brand-500/40 dark:hover:bg-brand-500/10">
                <div className="flex items-center justify-between">
                  <item.icon className="h-4 w-4 text-brand-500" />
                  <ArrowRight className="h-3.5 w-3.5 text-slate-300 transition group-hover:translate-x-0.5 group-hover:text-brand-500" />
                </div>
                <p className="mt-3 text-xl font-bold tabular-nums text-slate-900 dark:text-white">{item.value}</p>
                <p className="mt-0.5 text-[11px] font-medium leading-snug text-slate-500 dark:text-slate-400">{item.label}{item.sub ? ` (${item.sub})` : ''}</p>
              </Link>
            ))}
          </div>
        </section>

        <section className="card p-6">
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div>
              <h2 className="section-title">Project & coding momentum</h2>
              <p className="muted mt-0.5">
                {projectProgress.activeProjectTitle
                  ? `Active project: ${projectProgress.activeProjectTitle} (${projectProgress.activeProjectProgress}% milestones)`
                  : 'No active project yet — generate one in the Project Engine.'}
              </p>
            </div>
            <Link to="/coding-lab" className="link text-xs whitespace-nowrap">Coding Lab <ArrowRight className="inline h-3 w-3" /></Link>
          </div>
          <div className="mt-4 grid grid-cols-3 gap-3 text-center">
            {[
              { label: 'Solved', value: data.codingSolved, cls: 'text-emerald-600 dark:text-emerald-400' },
              { label: 'Submissions', value: data.codingSubmissions, cls: 'text-slate-900 dark:text-white' },
              { label: 'Acceptance', value: `${data.acceptanceRate ?? 0}%`, cls: 'text-brand-600 dark:text-brand-300' },
            ].map((s) => (
              <div key={s.label} className="card-muted px-2 py-3">
                <p className={`text-xl font-bold tabular-nums ${s.cls}`}>{s.value}</p>
                <p className="mt-0.5 text-[11px] text-slate-500 dark:text-slate-400">{s.label}</p>
              </div>
            ))}
          </div>
          <div className="mt-4 h-44 w-full">
            {codingChart.some((c) => c.value > 0) ? (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={codingChart} margin={{ top: 8, right: 8, left: -26, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke={CHART.grid} vertical={false} />
                  <XAxis dataKey="label" tick={{ fontSize: 10, fill: CHART.axis }} />
                  <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: CHART.axis }} />
                  <Tooltip content={<ChartTooltip />} cursor={{ fill: 'rgba(99,102,241,0.06)' }} />
                  <Bar dataKey="value" name="Submissions" radius={[5, 5, 0, 0]} maxBarSize={22}>
                    {codingChart.map((entry, idx) => (
                      <Cell key={idx} fill={CHART.theory} />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            ) : (
              <div className="flex h-full flex-col items-center justify-center rounded-xl border border-dashed border-slate-200 text-center dark:border-slate-700">
                <p className="text-sm font-medium text-slate-600 dark:text-slate-300">No coding submissions in the last 14 days</p>
                <p className="mt-1 max-w-xs text-xs text-slate-400">Submissions executed by Judge0 appear here. In demo mode they are saved as “not executed”.</p>
              </div>
            )}
          </div>
          <p className="mt-3 flex items-center gap-1.5 text-[11px] text-slate-400">
            <span className={`inline-block h-1.5 w-1.5 rounded-full ${aiLive ? 'bg-emerald-500' : 'bg-amber-500'}`} />
            AI provider: {aiLive ? 'live' : 'demo engine'} · Code execution: {judge0Configured ? 'Judge0 configured' : 'static inspection only'}
          </p>
        </section>
      </div>

      {/* Recent feedback */}
      <section className="card p-6">
        <div className="flex items-start justify-between gap-3">
          <div>
            <h2 className="section-title">Recent feedback</h2>
            <p className="muted mt-0.5">Narratives and evaluations generated by your latest activities, newest first.</p>
          </div>
        </div>
        {(data.recentFeedback || []).length === 0 ? (
          <EmptyState className="mt-4" icon={Sparkles} title="No feedback yet" description="Feedback from assessments, projects, code reviews and mentor sessions will collect here." />
        ) : (
          <ul className="mt-4 space-y-3">
            {data.recentFeedback.map((f, idx) => (
              <li key={idx} className="card-muted p-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <p className="text-sm font-semibold text-slate-800 dark:text-slate-100">{f.title}</p>
                  <div className="flex items-center gap-2 text-[11px] text-slate-400">
                    {f.demo && <DemoBadge>Demo-generated</DemoBadge>}
                    <span className="chip bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300">{f.source}</span>
                    <span title={formatDateTime(f.at)}>{relativeTime(f.at)}</span>
                  </div>
                </div>
                <p className="mt-1.5 text-sm leading-relaxed text-slate-600 dark:text-slate-400">{f.text}</p>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}
