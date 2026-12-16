import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  BookOpen,
  CheckCircle2,
  Circle,
  Clock,
  ExternalLink,
  ListChecks,
  Map as MapIcon,
  PlayCircle,
  RefreshCw,
  Sparkles,
  Target,
  Wrench,
} from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { Alert, Badge, DemoBadge, EmptyState, PageHeader, PageLoader, ProgressBar, StatusChip } from '../components/ui.jsx';
import { CATEGORY_LABELS, formatDateTime, titleCase } from '../lib/format.js';

const ACTIVITY_ICONS = {
  COURSE: BookOpen,
  PRACTICE: Wrench,
  READING: BookOpen,
  PROJECT: Target,
  SIMULATION: ListChecks,
};

const NEXT_STATUS = { PENDING: 'IN_PROGRESS', IN_PROGRESS: 'COMPLETED', COMPLETED: 'PENDING' };
const NEXT_LABEL = { PENDING: 'Start', IN_PROGRESS: 'Mark complete', COMPLETED: 'Reopen' };

export default function RoadmapPage() {
  const [roadmap, setRoadmap] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [updatingId, setUpdatingId] = useState(null);
  const [generating, setGenerating] = useState(false);
  const [targetWeeks, setTargetWeeks] = useState(8);
  const [showGenerate, setShowGenerate] = useState(false);
  const [filter, setFilter] = useState('ALL');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get('/roadmap');
      setRoadmap(data);
      if (data?.targetWeeks) setTargetWeeks(data.targetWeeks);
    } catch (err) {
      setError(errorMessage(err, 'Unable to load your learning roadmap.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const updateStatus = async (activity, status) => {
    setUpdatingId(activity.id);
    setError('');
    setNotice('');
    try {
      const { data } = await api.patch(`/roadmap/activities/${activity.id}`, { status });
      setRoadmap(data);
      if (status === 'COMPLETED') {
        setNotice(`“${activity.title}” marked complete. Roadmap progress updated — completing roadmap activities does not change skill scores, which come from assessments, projects, simulations and code reviews.`);
      }
    } catch (err) {
      setError(errorMessage(err, 'Unable to update the activity.'));
    } finally {
      setUpdatingId(null);
    }
  };

  const generate = async () => {
    setGenerating(true);
    setError('');
    setNotice('');
    try {
      const { data } = await api.post('/roadmap/generate', { targetWeeks: Number(targetWeeks) || 8 });
      setRoadmap(data);
      setShowGenerate(false);
      setNotice('A new roadmap was generated from your current skill evidence. Your weakest evidenced skills are prioritised first.');
    } catch (err) {
      setError(errorMessage(err, 'Unable to generate the roadmap.'));
    } finally {
      setGenerating(false);
    }
  };

  const weeks = useMemo(() => {
    if (!roadmap) return [];
    return (roadmap.weeks || [])
      .map((w) => ({ ...w, activities: (w.activities || []).filter((a) => filter === 'ALL' || a.status === filter) }))
      .filter((w) => w.activities.length > 0);
  }, [roadmap, filter]);

  if (loading) return <PageLoader label="Loading your learning roadmap…" />;

  if (error && !roadmap) {
    return (
      <div className="space-y-4">
        <Alert tone="error" title="Could not load the roadmap">{error}</Alert>
        <button className="btn-primary" onClick={load}><RefreshCw className="h-4 w-4" /> Retry</button>
      </div>
    );
  }

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        icon={MapIcon}
        title="Learning Roadmap"
        subtitle="A week-by-week plan generated from your weakest evidenced skills — not a generic syllabus. Complete activities, then prove your skills in assessments and projects."
        badge={roadmap?.demo ? <DemoBadge>Seeded demo roadmap</DemoBadge> : null}
        actions={
          <>
            <button type="button" className="btn-secondary" onClick={load}><RefreshCw className="h-4 w-4" /> Refresh</button>
            <button type="button" className="btn-primary" onClick={() => setShowGenerate((v) => !v)}>
              <Sparkles className="h-4 w-4" /> Regenerate roadmap
            </button>
          </>
        }
      />

      {error && <Alert tone="error">{error}</Alert>}
      {notice && <Alert tone="success">{notice}</Alert>}

      {showGenerate && (
        <section className="card p-6">
          <h2 className="section-title">Regenerate from current evidence</h2>
          <p className="muted mt-1">
            The planner picks up to 4 of your weakest evidenced skills plus caps the plan with a capstone week. Choose how many weeks the plan should span (4–16).
          </p>
          <div className="mt-4 flex flex-col gap-3 sm:flex-row sm:items-end">
            <div className="w-full sm:w-48">
              <label className="label" htmlFor="targetWeeks">Target weeks</label>
              <input
                id="targetWeeks"
                type="number"
                min={4}
                max={16}
                className="input"
                value={targetWeeks}
                onChange={(e) => setTargetWeeks(e.target.value)}
              />
            </div>
            <button type="button" className="btn-primary" onClick={generate} disabled={generating}>
              {generating ? <RefreshCw className="h-4 w-4 animate-spin" /> : <Sparkles className="h-4 w-4" />}
              {generating ? 'Generating…' : 'Generate roadmap'}
            </button>
            <button type="button" className="btn-ghost" onClick={() => setShowGenerate(false)}>Cancel</button>
          </div>
          <p className="mt-3 text-xs text-slate-400">
            If you have no evidence yet, the roadmap falls back to a baseline plan until you complete an assessment. Regenerating replaces your active roadmap and its progress.
          </p>
        </section>
      )}

      {!roadmap ? (
        <EmptyState
          icon={MapIcon}
          title="No roadmap yet"
          description="Take the diagnostic assessment to generate a roadmap focused on your weakest skills, or generate a baseline plan now."
          action={<button className="btn-primary" onClick={() => { setShowGenerate(true); }}><Sparkles className="h-4 w-4" /> Generate roadmap</button>}
        />
      ) : (
        <>
          <div className="grid gap-5 lg:grid-cols-3">
            <section className="card p-6 lg:col-span-2">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h2 className="text-lg font-bold tracking-tight text-slate-900 dark:text-white">{roadmap.title}</h2>
                  <p className="mt-1 text-sm leading-relaxed text-slate-600 dark:text-slate-400">{roadmap.summary}</p>
                </div>
                <Badge>{roadmap.targetWeeks} weeks</Badge>
              </div>
              <div className="mt-5">
                <div className="mb-1.5 flex items-center justify-between text-xs font-medium text-slate-500 dark:text-slate-400">
                  <span>{roadmap.completedActivities} of {roadmap.totalActivities} activities completed</span>
                  <span className="tabular-nums font-semibold text-slate-700 dark:text-slate-200">{roadmap.progressPercent}%</span>
                </div>
                <ProgressBar value={roadmap.progressPercent} className="h-2.5" colorClass="bg-gradient-to-r from-brand-500 to-violet-500" />
              </div>
              <div className="mt-5 grid grid-cols-3 gap-3 text-center">
                <div className="card-muted px-2 py-3">
                  <p className="text-xl font-bold tabular-nums text-slate-900 dark:text-white">{roadmap.totalActivities}</p>
                  <p className="text-[11px] text-slate-500">activities</p>
                </div>
                <div className="card-muted px-2 py-3">
                  <p className="text-xl font-bold tabular-nums text-emerald-600 dark:text-emerald-400">{roadmap.completedActivities}</p>
                  <p className="text-[11px] text-slate-500">completed</p>
                </div>
                <div className="card-muted px-2 py-3">
                  <p className="text-xl font-bold tabular-nums text-brand-600 dark:text-brand-300">{Math.max(0, roadmap.totalActivities - roadmap.completedActivities)}</p>
                  <p className="text-[11px] text-slate-500">remaining</p>
                </div>
              </div>
              <p className="mt-4 text-[11px] text-slate-400">
                Generated {formatDateTime(roadmap.generatedAt)} · {roadmap.demo ? 'Seeded demo roadmap (demo=true)' : 'Generated from your evidence'}
              </p>
            </section>

            <section className="card flex flex-col justify-between p-6">
              <div>
                <h2 className="section-title flex items-center gap-2"><Clock className="h-4 w-4 text-brand-500" /> How this plan works</h2>
                <ul className="mt-3 space-y-2.5 text-sm text-slate-600 dark:text-slate-400">
                  <li className="flex gap-2"><CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-500" /> Each week targets one skill from your gap analysis.</li>
                  <li className="flex gap-2"><CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-500" /> The final week is always a capstone that ties the skills together.</li>
                  <li className="flex gap-2"><CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-500" /> Marking activities complete tracks your plan progress — it does not inflate skill scores.</li>
                  <li className="flex gap-2"><CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-500" /> Scores only come from assessments, executed code, project evaluations, simulations and code reviews.</li>
                </ul>
              </div>
              <div className="mt-5 flex flex-wrap gap-2">
                <Link to="/coding-lab" className="btn-secondary !py-2 text-xs">Practice in Coding Lab</Link>
                <Link to="/project-engine" className="btn-secondary !py-2 text-xs">Build a project</Link>
              </div>
            </section>
          </div>

          {/* Status filter */}
          <div className="flex flex-wrap items-center gap-2">
            {[
              { value: 'ALL', label: 'All activities' },
              { value: 'PENDING', label: 'Pending' },
              { value: 'IN_PROGRESS', label: 'In progress' },
              { value: 'COMPLETED', label: 'Completed' },
            ].map((f) => (
              <button
                key={f.value}
                type="button"
                onClick={() => setFilter(f.value)}
                className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                  filter === f.value
                    ? 'bg-brand-600 text-white shadow-sm'
                    : 'bg-white text-slate-600 ring-1 ring-slate-200 hover:bg-slate-50 dark:bg-slate-900 dark:text-slate-300 dark:ring-slate-700 dark:hover:bg-slate-800'
                }`}
              >
                {f.label}
              </button>
            ))}
          </div>

          {weeks.length === 0 ? (
            <EmptyState icon={ListChecks} title="No activities match this filter" description="Try another status filter to see the rest of your plan." />
          ) : (
            <div className="space-y-5">
              {weeks.map((week) => (
                <section key={week.weekNumber} className="card overflow-hidden">
                  <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 bg-slate-50/60 px-6 py-4 dark:border-slate-800 dark:bg-slate-800/30">
                    <div className="flex items-center gap-3">
                      <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-brand-500 to-violet-500 text-sm font-bold text-white shadow-glow">
                        W{week.weekNumber}
                      </span>
                      <div>
                        <p className="text-[11px] font-semibold uppercase tracking-wide text-slate-400">Week {week.weekNumber}</p>
                        <h3 className="text-base font-semibold text-slate-900 dark:text-white">{week.theme}</h3>
                      </div>
                    </div>
                    <div className="flex items-center gap-3">
                      <span className="text-xs text-slate-500 dark:text-slate-400">{week.completedActivities}/{week.totalActivities} done</span>
                      <div className="w-28"><ProgressBar value={week.totalActivities ? (week.completedActivities / week.totalActivities) * 100 : 0} className="h-1.5" /></div>
                    </div>
                  </div>
                  <ul className="divide-y divide-slate-100 dark:divide-slate-800">
                    {week.activities.map((a) => {
                      const Icon = ACTIVITY_ICONS[a.type] || BookOpen;
                      const done = a.status === 'COMPLETED';
                      const busy = updatingId === a.id;
                      return (
                        <li key={a.id} className="flex flex-col gap-3 px-6 py-4 sm:flex-row sm:items-center sm:justify-between">
                          <div className="flex min-w-0 items-start gap-3.5">
                            <button
                              type="button"
                              onClick={() => updateStatus(a, done ? 'PENDING' : 'COMPLETED')}
                              disabled={busy}
                              className={`mt-0.5 shrink-0 rounded-full transition ${done ? 'text-emerald-500 hover:text-emerald-600' : 'text-slate-300 hover:text-brand-500 dark:text-slate-600'}`}
                              title={done ? 'Mark as pending' : 'Mark as completed'}
                              aria-label={done ? `Reopen ${a.title}` : `Complete ${a.title}`}
                            >
                              {done ? <CheckCircle2 className="h-5 w-5" /> : <Circle className="h-5 w-5" />}
                            </button>
                            <div className="min-w-0">
                              <p className={`text-sm font-semibold ${done ? 'text-slate-500 line-through dark:text-slate-400' : 'text-slate-800 dark:text-slate-100'}`}>{a.title}</p>
                              <p className="mt-1 text-sm leading-relaxed text-slate-500 dark:text-slate-400">{a.description}</p>
                              <div className="mt-2 flex flex-wrap items-center gap-1.5 text-[11px] text-slate-500 dark:text-slate-400">
                                <span className="chip bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300"><Icon className="h-3 w-3" /> {titleCase(a.type)}</span>
                                {a.skill && <span className="chip bg-brand-50 text-brand-700 dark:bg-brand-500/10 dark:text-brand-300">{a.skill}</span>}
                                {a.estimatedHours != null && <span className="chip bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300"><Clock className="h-3 w-3" /> {a.estimatedHours}h</span>}
                                <StatusChip status={a.status} />
                                {done && a.completedAt && <span>Completed {formatDateTime(a.completedAt)}</span>}
                              </div>
                            </div>
                          </div>
                          <div className="flex shrink-0 items-center gap-2 pl-9 sm:pl-0">
                            {a.resourceUrl && (
                              <a href={a.resourceUrl} target="_blank" rel="noreferrer" className="btn-ghost !px-2.5 !py-1.5 text-xs" title="Open resource">
                                <ExternalLink className="h-3.5 w-3.5" />
                              </a>
                            )}
                            <button
                              type="button"
                              className="btn-secondary !px-3 !py-1.5 text-xs"
                              disabled={busy}
                              onClick={() => updateStatus(a, NEXT_STATUS[a.status] || 'IN_PROGRESS')}
                            >
                              <PlayCircle className="h-3.5 w-3.5" /> {busy ? 'Saving…' : NEXT_LABEL[a.status] || 'Update'}
                            </button>
                          </div>
                        </li>
                      );
                    })}
                  </ul>
                </section>
              ))}
            </div>
          )}

          <p className="text-center text-[11px] text-slate-400">
            Skill focus areas: {(roadmap.activities || []).map((a) => a.skill).filter(Boolean).filter((v, i, arr) => arr.indexOf(v) === i).join(' · ') || 'Baseline plan'}
          </p>
        </>
      )}
    </div>
  );
}
