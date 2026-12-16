import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import {
  BarChart3,
  BookOpen,
  CheckCircle2,
  Code2,
  Database,
  FileText,
  GitBranch,
  Plus,
  RefreshCw,
  Save,
  Search,
  Settings2,
  ShieldCheck,
  SlidersHorizontal,
  Trash2,
  UserCheck,
  UserX,
  Users,
  X,
} from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { useAuth } from '../context/AuthContext.jsx';
import { Alert, Badge, DemoBadge, EmptyState, PageHeader, PageLoader, ProgressBar, Spinner, StatCard, Tabs } from '../components/ui.jsx';
import { formatDate, formatDateTime, scoreColor, titleCase } from '../lib/format.js';

const WEIGHT_KEYS = ['coding', 'problemSolving', 'projectDevelopment', 'debugging', 'databaseApi', 'workflow', 'communication'];
const WEIGHT_LABELS = {
  coding: 'Coding ability',
  problemSolving: 'Problem solving',
  projectDevelopment: 'Project development',
  debugging: 'Debugging',
  databaseApi: 'Database & API',
  workflow: 'Workflow & Git',
  communication: 'Communication',
};
const CHART = { brand: '#6366f1', rose: '#f43f5e', grid: 'rgba(148,163,184,0.2)', axis: '#94a3b8' };

const EMPTY_CHALLENGE = {
  title: '',
  slug: '',
  description: '',
  category: 'DSA',
  difficulty: 'EASY',
  primaryLanguage: 'java',
  starterCode: '',
  solutionHint: '',
  points: 50,
  skill: '',
  inputFormat: '',
  outputFormat: '',
  testCases: [{ input: '', expectedOutput: '', hidden: false, explanation: '' }],
};

function GapTooltip({ active, payload, label }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs shadow-lg dark:border-slate-700 dark:bg-slate-900">
      <p className="mb-1 font-semibold text-slate-700 dark:text-slate-200">{label}</p>
      {payload.map((p) => (
        <p key={p.dataKey} className="flex items-center gap-2 text-slate-600 dark:text-slate-300">
          <span className="h-2 w-2 rounded-full" style={{ background: p.color || p.fill }} />
          {p.name}: <span className="font-semibold tabular-nums">{Math.round(p.value * 10) / 10}</span>
        </p>
      ))}
    </div>
  );
}

export default function AdminPage() {
  const { user } = useAuth();
  const [tab, setTab] = useState('overview');
  const [stats, setStats] = useState(null);
  const [content, setContent] = useState([]);
  const [challenges, setChallenges] = useState([]);
  const [weights, setWeights] = useState(null);
  const [weightInputs, setWeightInputs] = useState({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  // students
  const [studentQuery, setStudentQuery] = useState('');
  const [busyUser, setBusyUser] = useState(null);
  const [confirmDelete, setConfirmDelete] = useState(null);

  // challenges
  const [challengeModal, setChallengeModal] = useState(null); // { mode: 'create'|'edit', form, id }
  const [challengeError, setChallengeError] = useState('');
  const [savingChallenge, setSavingChallenge] = useState(false);
  const [deletingChallengeId, setDeletingChallengeId] = useState(null);

  // weights
  const [savingWeights, setSavingWeights] = useState(false);
  const [weightError, setWeightError] = useState('');

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [s, c, ch, w] = await Promise.all([
        api.get('/admin/stats'),
        api.get('/admin/content'),
        api.get('/admin/challenges'),
        api.get('/admin/settings/weights'),
      ]);
      setStats(s.data);
      setContent(c.data || []);
      setChallenges(ch.data || []);
      setWeights(w.data || {});
      setWeightInputs(Object.fromEntries(WEIGHT_KEYS.map((k) => [k, Math.round((w.data?.[k] ?? 0) * 1000) / 10])));
    } catch (err) {
      setError(errorMessage(err, 'Unable to load admin data.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const flash = (msg) => {
    setNotice(msg);
    setError('');
  };

  // ------------------------------------------------------------------ users
  const toggleEnabled = async (row) => {
    setBusyUser(row.userId);
    setError('');
    setNotice('');
    try {
      const { data } = await api.put(`/admin/users/${row.userId}`, { enabled: !row.enabled, roles: row.roles });
      setStats((s) => (s ? { ...s, students: s.students.map((st) => (st.userId === row.userId ? data : st)) } : s));
      flash(`${row.fullName} has been ${data.enabled ? 'enabled' : 'disabled'}.`);
      loadAll();
    } catch (err) {
      setError(errorMessage(err, 'Unable to update the user.'));
    } finally {
      setBusyUser(null);
    }
  };

  const toggleRole = async (row, role) => {
    const nextRoles = row.roles.includes(role) ? row.roles.filter((r) => r !== role) : [...row.roles, role];
    setBusyUser(row.userId);
    setError('');
    setNotice('');
    try {
      await api.put(`/admin/users/${row.userId}`, { enabled: row.enabled, roles: nextRoles });
      flash(`${row.fullName}'s roles updated to ${nextRoles.join(', ')}.`);
      loadAll();
    } catch (err) {
      setError(errorMessage(err, 'Unable to update roles.'));
    } finally {
      setBusyUser(null);
    }
  };

  const deleteStudent = async (row) => {
    setBusyUser(row.userId);
    setError('');
    try {
      await api.delete(`/admin/students/${row.profileId}`);
      setConfirmDelete(null);
      flash(`${row.fullName} and all related data were deleted.`);
      loadAll();
    } catch (err) {
      setError(errorMessage(err, 'Unable to delete the student.'));
      setConfirmDelete(null);
    } finally {
      setBusyUser(null);
    }
  };

  // ------------------------------------------------------------------ challenges
  const openCreate = () => {
    setChallengeError('');
    setChallengeModal({ mode: 'create', id: null, form: { ...EMPTY_CHALLENGE, testCases: [{ input: '', expectedOutput: '', hidden: false, explanation: '' }] } });
  };

  const openEdit = (c) => {
    setChallengeError('');
    setChallengeModal({
      mode: 'edit',
      id: c.id,
      form: {
        title: c.title || '',
        slug: c.slug || '',
        description: c.description || '',
        category: c.category || 'DSA',
        difficulty: c.difficulty || 'EASY',
        primaryLanguage: c.primaryLanguage || 'java',
        starterCode: c.starterCode || '',
        solutionHint: c.solutionHint || '',
        points: c.points ?? 50,
        skill: c.skill || '',
        inputFormat: c.inputFormat || '',
        outputFormat: c.outputFormat || '',
        testCases: (c.testCases || []).map((t) => ({ input: t.input || '', expectedOutput: t.expectedOutput || '', hidden: Boolean(t.hidden), explanation: t.explanation || '' })),
      },
    });
  };

  const updateCf = (key, value) => setChallengeModal((m) => (m ? { ...m, form: { ...m.form, [key]: value } } : m));
  const updateTc = (idx, key, value) =>
    setChallengeModal((m) => {
      if (!m) return m;
      const testCases = m.form.testCases.map((t, i) => (i === idx ? { ...t, [key]: value } : t));
      return { ...m, form: { ...m.form, testCases } };
    });
  const addTc = () =>
    setChallengeModal((m) => (m ? { ...m, form: { ...m.form, testCases: [...m.form.testCases, { input: '', expectedOutput: '', hidden: false, explanation: '' }] } } : m));
  const removeTc = (idx) =>
    setChallengeModal((m) => (m ? { ...m, form: { ...m.form, testCases: m.form.testCases.filter((_, i) => i !== idx) } } : m));

  const saveChallenge = async (e) => {
    e.preventDefault();
    const f = challengeModal.form;
    setChallengeError('');
    if (!f.title.trim() || !f.description.trim()) {
      setChallengeError('Title and description are required.');
      return;
    }
    if (f.testCases.length === 0 || f.testCases.some((t) => t.expectedOutput === '' || t.expectedOutput == null)) {
      setChallengeError('Add at least one test case and give every test case an expected output.');
      return;
    }
    setSavingChallenge(true);
    try {
      const payload = {
        title: f.title.trim(),
        slug: f.slug.trim() || null,
        description: f.description.trim(),
        category: f.category.trim() || null,
        difficulty: f.difficulty,
        primaryLanguage: f.primaryLanguage,
        starterCode: f.starterCode,
        solutionHint: f.solutionHint.trim(),
        points: Number(f.points) || 50,
        skill: f.skill.trim() || null,
        inputFormat: f.inputFormat.trim(),
        outputFormat: f.outputFormat.trim(),
        testCases: f.testCases.map((t) => ({ input: t.input ?? '', expectedOutput: t.expectedOutput, hidden: Boolean(t.hidden), explanation: t.explanation.trim() })),
      };
      if (challengeModal.mode === 'create') {
        const { data } = await api.post('/admin/challenges', payload);
        flash(`Challenge “${data.title}” created.`);
      } else {
        const { data } = await api.put(`/admin/challenges/${challengeModal.id}`, payload);
        flash(`Challenge “${data.title}” updated.`);
      }
      setChallengeModal(null);
      await loadAll();
    } catch (err) {
      setChallengeError(errorMessage(err, 'Unable to save the challenge.'));
    } finally {
      setSavingChallenge(false);
    }
  };

  const deleteChallenge = async (c) => {
    setDeletingChallengeId(c.id);
    setError('');
    try {
      await api.delete(`/admin/challenges/${c.id}`);
      flash(`Challenge “${c.title}” deleted.`);
      await loadAll();
    } catch (err) {
      setError(errorMessage(err, 'Unable to delete the challenge.'));
    } finally {
      setDeletingChallengeId(null);
    }
  };

  // ------------------------------------------------------------------ weights
  const weightSum = useMemo(() => WEIGHT_KEYS.reduce((sum, k) => sum + (Number(weightInputs[k]) || 0), 0), [weightInputs]);

  const saveWeights = async (e) => {
    e.preventDefault();
    setWeightError('');
    setError('');
    const payload = {};
    for (const k of WEIGHT_KEYS) {
      const v = Number(weightInputs[k]);
      if (!Number.isFinite(v) || v < 0 || v > 100) {
        setWeightError(`Enter a value between 0 and 100 for ${WEIGHT_LABELS[k]}.`);
        return;
      }
      payload[k] = v;
    }
    if (weightSum <= 0) {
      setWeightError('At least one weight must be greater than zero.');
      return;
    }
    setSavingWeights(true);
    try {
      const { data } = await api.put('/admin/settings/weights', { weights: payload });
      setWeights(data);
      setWeightInputs(Object.fromEntries(WEIGHT_KEYS.map((k) => [k, Math.round((data[k] ?? 0) * 1000) / 10])));
      flash(`Readiness weights updated and normalised to sum to 100% (${WEIGHT_KEYS.map((k) => `${WEIGHT_LABELS[k]} ${Math.round((data[k] ?? 0) * 1000) / 10}%`).join(', ')}).`);
    } catch (err) {
      setWeightError(errorMessage(err, 'Unable to update weights.'));
    } finally {
      setSavingWeights(false);
    }
  };

  if (loading && !stats) return <PageLoader label="Loading admin dashboard…" />;

  if (error && !stats) {
    return (
      <div className="space-y-4">
        <Alert tone="error" title="Could not load the admin dashboard">{error}</Alert>
        <button className="btn-primary" onClick={loadAll}><RefreshCw className="h-4 w-4" /> Retry</button>
      </div>
    );
  }

  const students = stats?.students || [];
  const filteredStudents = students.filter((s) => {
    const q = studentQuery.trim().toLowerCase();
    if (!q) return true;
    return [s.fullName, s.email, s.degree, s.branch, s.college, s.careerGoal].some((v) => (v || '').toLowerCase().includes(q));
  });
  const gapChart = (stats?.commonGaps || []).map((g) => ({ name: g.skill, theory: g.averageTheory, practical: g.averagePractical, gap: g.averageGap, affected: g.studentsAffected }));

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        icon={ShieldCheck}
        title="Admin Dashboard"
        subtitle="Platform-wide analytics from real stored activity, student account management, challenge authoring and readiness score configuration."
        badge={stats?.demoDataPresent ? <DemoBadge>Demo data present</DemoBadge> : null}
        actions={<button type="button" className="btn-secondary" onClick={loadAll} disabled={loading}><RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} /> Refresh</button>}
      />

      {error && <Alert tone="error">{error}</Alert>}
      {notice && <Alert tone="success">{notice}</Alert>}

      <Tabs
        value={tab}
        onChange={(v) => { setTab(v); setNotice(''); setError(''); }}
        tabs={[
          { value: 'overview', label: 'Overview', count: undefined },
          { value: 'students', label: 'Students', count: students.length },
          { value: 'challenges', label: 'Challenges', count: challenges.length },
          { value: 'weights', label: 'Readiness weights' },
          { value: 'content', label: 'Learning content' },
        ]}
      />

      {/* ------------------------------------------------------------------ OVERVIEW */}
      {tab === 'overview' && stats && (
        <>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard label="Total users" value={stats.totalUsers} sub={`${stats.totalStudents} students · ${stats.activeStudents} active`} icon={Users} tone="brand" />
            <StatCard label="Average readiness" value={<span className={scoreColor(stats.averageReadiness)}>{stats.averageReadiness}</span>} sub="Across assessed students only" icon={BarChart3} tone="violet" />
            <StatCard label="Assessments" value={`${stats.completedAssessments}/${stats.totalAssessments}`} sub="completed / started" icon={CheckCircle2} tone="emerald" />
            <StatCard label="Coding submissions" value={stats.totalSubmissions} sub={`${stats.acceptedSubmissions} accepted`} icon={Code2} tone="amber" />
          </div>

          <div className="grid gap-5 xl:grid-cols-3">
            <section className="card p-6 xl:col-span-2">
              <h2 className="section-title">Most common skill gaps</h2>
              <p className="muted mt-0.5">Average theory and practical scores across students with recorded evidence. A tall indigo bar above a short green bar signals a theory–practice gap.</p>
              {gapChart.length === 0 ? (
                <EmptyState className="mt-5" icon={BarChart3} title="No skill evidence yet" description="Gap analytics appear once students complete assessments or practical activities." />
              ) : (
                <div className="mt-5 h-80 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={gapChart} margin={{ top: 8, right: 8, left: -18, bottom: 0 }} barGap={3}>
                      <CartesianGrid strokeDasharray="3 3" stroke={CHART.grid} vertical={false} />
                      <XAxis dataKey="name" tick={{ fontSize: 10, fill: CHART.axis }} interval={0} tickFormatter={(v) => (v.length > 16 ? `${v.slice(0, 15)}…` : v)} angle={-18} textAnchor="end" height={64} />
                      <YAxis domain={[0, 100]} tick={{ fontSize: 11, fill: CHART.axis }} />
                      <Tooltip content={<GapTooltip />} cursor={{ fill: 'rgba(99,102,241,0.06)' }} />
                      <Legend wrapperStyle={{ fontSize: 12 }} />
                      <Bar dataKey="theory" name="Avg theory" fill={CHART.brand} radius={[5, 5, 0, 0]} maxBarSize={20} />
                      <Bar dataKey="practical" name="Avg practical" fill="#10b981" radius={[5, 5, 0, 0]} maxBarSize={20} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              )}
            </section>

            <section className="card p-6">
              <h2 className="section-title">Platform activity</h2>
              <p className="muted mt-0.5">Totals recorded across all accounts.</p>
              <ul className="mt-4 space-y-2.5 text-sm">
                {[
                  ['Coding challenges', stats.totalChallenges, Code2],
                  ['Projects generated', stats.totalProjectsGenerated, FileText],
                  ['Projects evaluated', stats.totalProjectsEvaluated, CheckCircle2],
                  ['Code reviews', stats.totalCodeReviews, SlidersHorizontal],
                  ['Simulations completed', stats.totalSimulationsCompleted, GitBranch],
                  ['Mentor conversations', stats.totalMentorConversations, Users],
                ].map(([label, value, Icon]) => (
                  <li key={label} className="flex items-center justify-between gap-3 rounded-xl bg-slate-50 px-3.5 py-2.5 dark:bg-slate-800/60">
                    <span className="flex items-center gap-2 text-slate-600 dark:text-slate-400"><Icon className="h-4 w-4 text-brand-500" /> {label}</span>
                    <span className="font-bold tabular-nums text-slate-900 dark:text-white">{value}</span>
                  </li>
                ))}
              </ul>
              <div className="mt-4 rounded-xl bg-amber-50 px-3.5 py-3 text-[11px] leading-relaxed text-amber-900 dark:bg-amber-500/10 dark:text-amber-200">
                Demo accounts and demo submissions are included in raw counts but excluded from evidence-based averages, readiness scores and accepted-submission counts.
              </div>
            </section>
          </div>

          <section className="card overflow-hidden">
            <div className="px-6 py-5">
              <h2 className="section-title">Gap details</h2>
              <p className="muted mt-0.5">Skills ranked by average theory–practice gap across students with evidence.</p>
            </div>
            <div className="overflow-x-auto thin-scroll">
              <table className="table-base">
                <thead>
                  <tr><th>Skill</th><th>Category</th><th>Avg theory</th><th>Avg practical</th><th>Avg gap</th><th>Students affected</th></tr>
                </thead>
                <tbody>
                  {(stats.commonGaps || []).map((g) => (
                    <tr key={g.skill}>
                      <td className="font-semibold text-slate-800 dark:text-slate-100">{g.skill}</td>
                      <td className="text-xs text-slate-500">{titleCase(g.category)}</td>
                      <td className="tabular-nums">{g.averageTheory}</td>
                      <td className="tabular-nums">{g.averagePractical}</td>
                      <td className={`font-semibold tabular-nums ${g.averageGap >= 20 ? 'text-rose-600 dark:text-rose-400' : 'text-emerald-600 dark:text-emerald-400'}`}>+{g.averageGap}</td>
                      <td className="tabular-nums">{g.studentsAffected}</td>
                    </tr>
                  ))}
                  {(stats.commonGaps || []).length === 0 && <tr><td colSpan={6} className="!py-8 text-center text-slate-500">No gap data recorded yet.</td></tr>}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}

      {/* ------------------------------------------------------------------ STUDENTS */}
      {tab === 'students' && (
        <section className="card overflow-hidden">
          <div className="flex flex-col gap-3 border-b border-slate-100 px-6 py-5 dark:border-slate-800 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <h2 className="section-title">Students ({filteredStudents.length})</h2>
              <p className="muted mt-0.5">Enable or disable accounts, grant or revoke the ADMIN role, and delete non-demo students. You cannot disable, demote or delete yourself.</p>
            </div>
            <div className="relative sm:w-72">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input className="input !py-2 pl-9 text-sm" placeholder="Search name, email, college…" value={studentQuery} onChange={(e) => setStudentQuery(e.target.value)} aria-label="Search students" />
            </div>
          </div>
          {filteredStudents.length === 0 ? (
            <div className="p-6"><EmptyState icon={Users} title="No students match" description="Try a different search." /></div>
          ) : (
            <div className="overflow-x-auto thin-scroll">
              <table className="table-base">
                <thead>
                  <tr>
                    <th>Student</th>
                    <th>Academic</th>
                    <th>Assessed</th>
                    <th>Readiness</th>
                    <th>Roles</th>
                    <th>Status</th>
                    <th className="text-right">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredStudents.map((s) => {
                    const isSelf = s.userId === user?.id;
                    const busy = busyUser === s.userId;
                    return (
                      <tr key={s.profileId}>
                        <td>
                          <div className="flex items-center gap-2">
                            <p className="font-semibold text-slate-800 dark:text-slate-100">{s.fullName}</p>
                            {s.demo && <DemoBadge>Demo</DemoBadge>}
                            {isSelf && <Badge>You</Badge>}
                          </div>
                          <p className="text-xs text-slate-400">{s.email}</p>
                        </td>
                        <td className="text-xs text-slate-500">
                          {[s.degree, s.branch].filter(Boolean).join(' · ') || '—'}
                          {s.college && <div className="text-[11px] text-slate-400">{s.college}</div>}
                        </td>
                        <td>
                          {s.assessed ? (
                            <div className="text-xs">
                              <span className="text-slate-500">T <strong className="text-slate-700 dark:text-slate-200">{s.theoryAverage}</strong> · P <strong className="text-slate-700 dark:text-slate-200">{s.practicalAverage}</strong></span>
                            </div>
                          ) : (
                            <Badge tone="NOT_ASSESSED">No evidence</Badge>
                          )}
                        </td>
                        <td className="w-32">
                          <div className="mb-1 text-xs font-semibold tabular-nums text-slate-700 dark:text-slate-200">{s.readinessScore}</div>
                          <ProgressBar value={s.readinessScore} className="h-1.5" />
                        </td>
                        <td>
                          <div className="flex flex-wrap gap-1">
                            {(s.roles || []).map((r) => (
                              <button
                                key={r}
                                type="button"
                                disabled={busy}
                                onClick={() => toggleRole(s, r)}
                                className={`chip transition ${r === 'ADMIN' ? 'bg-violet-50 text-violet-700 hover:bg-violet-100 dark:bg-violet-500/15 dark:text-violet-300' : 'bg-slate-100 text-slate-600 hover:bg-slate-200 dark:bg-slate-800 dark:text-slate-300 dark:hover:bg-slate-700'}`}
                                title={r === 'ADMIN' ? 'Remove admin role' : 'Grant admin role'}
                              >
                                {r}
                              </button>
                            ))}
                            {!s.roles.includes('ADMIN') && (
                              <button type="button" disabled={busy} onClick={() => toggleRole(s, 'ADMIN')} className="chip bg-white text-slate-500 ring-1 ring-slate-200 hover:text-violet-700 dark:bg-slate-900 dark:text-slate-400 dark:ring-slate-700">
                                <Plus className="h-3 w-3" /> ADMIN
                              </button>
                            )}
                          </div>
                        </td>
                        <td>
                          <span className={`chip ${s.enabled ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300' : 'bg-rose-50 text-rose-700 dark:bg-rose-500/10 dark:text-rose-300'}`}>
                            {s.enabled ? 'Active' : 'Disabled'}
                          </span>
                        </td>
                        <td>
                          <div className="flex flex-wrap justify-end gap-1.5">
                            <button
                              type="button"
                              className="btn-secondary !px-2.5 !py-1.5 text-xs"
                              disabled={busy || isSelf}
                              title={isSelf ? 'You cannot disable your own account' : s.enabled ? 'Disable account' : 'Enable account'}
                              onClick={() => toggleEnabled(s)}
                            >
                              {busy ? <Spinner className="h-3.5 w-3.5" /> : s.enabled ? <UserX className="h-3.5 w-3.5" /> : <UserCheck className="h-3.5 w-3.5" />}
                              {s.enabled ? 'Disable' : 'Enable'}
                            </button>
                            <button
                              type="button"
                              className="btn-danger !px-2.5 !py-1.5 text-xs"
                              disabled={busy || isSelf || s.demo || s.roles.includes('ADMIN')}
                              title={
                                isSelf
                                  ? 'You cannot delete your own account'
                                  : s.demo
                                    ? 'Demo accounts cannot be deleted — disable them instead'
                                    : s.roles.includes('ADMIN')
                                      ? 'Admin accounts cannot be deleted here; remove the ADMIN role first'
                                      : 'Delete student and all related data'
                              }
                              onClick={() => setConfirmDelete(s)}
                            >
                              <Trash2 className="h-3.5 w-3.5" /> Delete
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}

      {/* ------------------------------------------------------------------ CHALLENGES */}
      {tab === 'challenges' && (
        <>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-base font-semibold text-slate-900 dark:text-white">Coding challenges ({challenges.length})</h2>
              <p className="muted mt-0.5">Create, edit and remove challenges. Challenges with existing submissions are protected from deletion.</p>
            </div>
            <button type="button" className="btn-primary" onClick={openCreate}><Plus className="h-4 w-4" /> New challenge</button>
          </div>
          <section className="card overflow-hidden">
            <div className="overflow-x-auto thin-scroll">
              <table className="table-base">
                <thead>
                  <tr><th>Challenge</th><th>Category</th><th>Difficulty</th><th>Skill</th><th>Points</th><th>Tests</th><th>Submissions</th><th className="text-right">Actions</th></tr>
                </thead>
                <tbody>
                  {challenges.map((c) => (
                    <tr key={c.id}>
                      <td>
                        <p className="font-semibold text-slate-800 dark:text-slate-100">{c.title}</p>
                        <p className="text-[11px] text-slate-400">{c.slug} · {c.primaryLanguage}</p>
                      </td>
                      <td className="text-xs text-slate-500">{c.category}</td>
                      <td><Badge tone={c.difficulty}>{titleCase(c.difficulty)}</Badge></td>
                      <td className="text-xs text-slate-500">{c.skill || '—'}</td>
                      <td className="tabular-nums">{c.points}</td>
                      <td className="tabular-nums">{c.testCases?.length ?? 0}</td>
                      <td className="tabular-nums">{c.submissions}</td>
                      <td>
                        <div className="flex justify-end gap-1.5">
                          <button type="button" className="btn-secondary !px-2.5 !py-1.5 text-xs" onClick={() => openEdit(c)}>Edit</button>
                          <button
                            type="button"
                            className="btn-danger !px-2.5 !py-1.5 text-xs"
                            disabled={c.submissions > 0 || deletingChallengeId === c.id}
                            title={c.submissions > 0 ? 'This challenge has submissions and cannot be deleted. Edit it instead.' : 'Delete challenge'}
                            onClick={() => deleteChallenge(c)}
                          >
                            {deletingChallengeId === c.id ? <Spinner className="h-3.5 w-3.5" /> : <Trash2 className="h-3.5 w-3.5" />} Delete
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                  {challenges.length === 0 && <tr><td colSpan={8} className="!py-8 text-center text-slate-500">No challenges yet.</td></tr>}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}

      {/* ------------------------------------------------------------------ WEIGHTS */}
      {tab === 'weights' && weights && (
        <div className="grid gap-5 lg:grid-cols-3">
          <form onSubmit={saveWeights} className="card space-y-4 p-6 lg:col-span-2">
            <div>
              <h2 className="section-title flex items-center gap-2"><SlidersHorizontal className="h-4 w-4 text-brand-500" /> Readiness score weights</h2>
              <p className="muted mt-1">
                Enter a relative weight (0–100) for each of the seven evidence dimensions. On save, the backend normalises them into fractions that sum to 1.0
                and uses them for every student's readiness score.
              </p>
            </div>
            {weightError && <Alert tone="error">{weightError}</Alert>}
            <div className="space-y-3">
              {WEIGHT_KEYS.map((k) => (
                <div key={k} className="flex flex-col gap-2 rounded-xl border border-slate-200 p-3.5 dark:border-slate-700 sm:flex-row sm:items-center sm:justify-between">
                  <div className="min-w-0">
                    <label htmlFor={`w-${k}`} className="text-sm font-medium text-slate-800 dark:text-slate-200">{WEIGHT_LABELS[k]}</label>
                    <p className="text-[11px] text-slate-400">Currently {Math.round((weights[k] ?? 0) * 1000) / 10}% of total readiness</p>
                  </div>
                  <div className="flex items-center gap-2">
                    <input
                      id={`w-${k}`}
                      type="number"
                      min="0"
                      max="100"
                      step="0.1"
                      className="input !w-28 text-right tabular-nums"
                      value={weightInputs[k] ?? ''}
                      onChange={(e) => setWeightInputs((w) => ({ ...w, [k]: e.target.value }))}
                    />
                    <span className="text-xs text-slate-400">/ 100</span>
                  </div>
                </div>
              ))}
            </div>
            <div className="flex flex-col gap-3 border-t border-slate-100 pt-4 dark:border-slate-800 sm:flex-row sm:items-center sm:justify-between">
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Entered total: <strong className="tabular-nums text-slate-700 dark:text-slate-200">{Math.round(weightSum * 10) / 10}</strong> — will be normalised to 100%.
              </p>
              <button type="submit" className="btn-primary" disabled={savingWeights}>
                {savingWeights ? <Spinner className="h-4 w-4" /> : <Save className="h-4 w-4" />} {savingWeights ? 'Saving…' : 'Save weights'}
              </button>
            </div>
          </form>

          <div className="space-y-5">
            <section className="card p-6">
              <h2 className="section-title">Effective distribution</h2>
              <div className="mt-4 space-y-3">
                {WEIGHT_KEYS.map((k) => {
                  const pct = Math.round((weights[k] ?? 0) * 1000) / 10;
                  return (
                    <div key={k}>
                      <div className="mb-1 flex justify-between text-xs">
                        <span className="font-medium text-slate-600 dark:text-slate-400">{WEIGHT_LABELS[k]}</span>
                        <span className="tabular-nums font-semibold text-slate-800 dark:text-slate-200">{pct}%</span>
                      </div>
                      <ProgressBar value={pct} className="h-1.5" colorClass="bg-brand-500" />
                    </div>
                  );
                })}
              </div>
              <p className="mt-4 text-[11px] leading-relaxed text-slate-400">
                Changes affect future readiness computations immediately. Saved values are rounded fractions; all seven keys are required and each must be between 0 and 100.
              </p>
            </section>
            <Alert tone="info">
              <Settings2 className="mr-1.5 inline h-4 w-4" /> Weights are stored in the platform settings table under <code className="font-mono text-xs">readiness.weights</code>. A dimension with no evidence still scores 0 regardless of its weight.
            </Alert>
          </div>
        </div>
      )}

      {/* ------------------------------------------------------------------ CONTENT */}
      {tab === 'content' && (
        <section className="space-y-4">
          <div>
            <h2 className="text-base font-semibold text-slate-900 dark:text-white">Curated learning content ({content.length} skills)</h2>
            <p className="muted mt-0.5">The exercise library the roadmap planner draws from, grouped by skill.</p>
          </div>
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            {content.map((row) => (
              <article key={row.skillId} className="card p-5">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <h3 className="text-sm font-semibold text-slate-900 dark:text-white">{row.skill}</h3>
                    <p className="mt-0.5 text-[11px] font-medium uppercase tracking-wide text-slate-400">{titleCase(row.category)}</p>
                  </div>
                  <div className="flex shrink-0 gap-1.5">
                    <Badge>{row.exercises?.length ?? 0} exercises</Badge>
                  </div>
                </div>
                {row.description && <p className="mt-2 text-xs leading-relaxed text-slate-500 dark:text-slate-400">{row.description}</p>}
                <ul className="mt-3 space-y-2">
                  {(row.exercises || []).map((ex, i) => (
                    <li key={i} className="rounded-lg bg-slate-50 px-3 py-2 text-xs dark:bg-slate-800/60">
                      <div className="flex items-center justify-between gap-2">
                        <span className="font-semibold text-slate-700 dark:text-slate-200">{ex.title}</span>
                        <span className="shrink-0 text-[10px] font-medium uppercase tracking-wide text-slate-400">{titleCase(ex.type)} · {ex.hours}h</span>
                      </div>
                      <p className="mt-1 leading-relaxed text-slate-500 dark:text-slate-400">{ex.description}</p>
                    </li>
                  ))}
                  {(row.exercises || []).length === 0 && <li className="text-xs text-slate-400">No curated exercises for this skill.</li>}
                </ul>
                <p className="mt-3 flex items-center gap-1.5 text-[11px] text-slate-400"><BookOpen className="h-3.5 w-3.5" /> {row.challengeCount} linked coding challenge(s)</p>
              </article>
            ))}
          </div>
        </section>
      )}

      {/* ------------------------------------------------------------------ DELETE CONFIRM */}
      {confirmDelete && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
          <div className="absolute inset-0 bg-slate-950/50 backdrop-blur-sm" onClick={() => setConfirmDelete(null)} aria-hidden="true" />
          <div className="relative z-10 w-full max-w-md animate-fade-in rounded-2xl bg-white p-6 shadow-2xl dark:bg-slate-900" role="dialog" aria-modal="true">
            <h2 className="text-lg font-bold text-slate-900 dark:text-white">Delete student account?</h2>
            <p className="mt-2 text-sm leading-relaxed text-slate-600 dark:text-slate-400">
              <strong className="font-semibold text-slate-800 dark:text-slate-200">{confirmDelete.fullName}</strong> ({confirmDelete.email}) and every related record — assessments,
              skill evidence, roadmaps, projects, submissions, simulations, code reviews, conversations, reports and portfolio — will be permanently deleted.
              This cannot be undone.
            </p>
            <div className="mt-5 flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
              <button type="button" className="btn-secondary" onClick={() => setConfirmDelete(null)}>Cancel</button>
              <button type="button" className="btn-danger" disabled={busyUser === confirmDelete.userId} onClick={() => deleteStudent(confirmDelete)}>
                {busyUser === confirmDelete.userId ? <Spinner className="h-4 w-4" /> : <Trash2 className="h-4 w-4" />} Delete permanently
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ------------------------------------------------------------------ CHALLENGE MODAL */}
      {challengeModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
          <div className="absolute inset-0 bg-slate-950/50 backdrop-blur-sm" onClick={() => setChallengeModal(null)} aria-hidden="true" />
          <form onSubmit={saveChallenge} className="relative z-10 flex max-h-[90vh] w-full max-w-3xl animate-fade-in flex-col overflow-hidden rounded-2xl bg-white shadow-2xl dark:bg-slate-900" role="dialog" aria-modal="true">
            <div className="flex items-center justify-between border-b border-slate-200 px-5 py-4 dark:border-slate-800">
              <h2 className="text-base font-semibold text-slate-900 dark:text-white">{challengeModal.mode === 'create' ? 'New coding challenge' : 'Edit coding challenge'}</h2>
              <button type="button" className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800" onClick={() => setChallengeModal(null)} aria-label="Close"><X className="h-4 w-4" /></button>
            </div>
            <div className="thin-scroll flex-1 space-y-4 overflow-y-auto px-5 py-4">
              {challengeError && <Alert tone="error">{challengeError}</Alert>}
              <div className="grid gap-4 sm:grid-cols-2">
                <div className="sm:col-span-2">
                  <label className="label" htmlFor="ch-title">Title *</label>
                  <input id="ch-title" className="input" maxLength={160} required value={challengeModal.form.title} onChange={(e) => updateCf('title', e.target.value)} />
                </div>
                <div>
                  <label className="label" htmlFor="ch-slug">Slug (optional)</label>
                  <input id="ch-slug" className="input" maxLength={160} placeholder="auto-generated from title" value={challengeModal.form.slug} onChange={(e) => updateCf('slug', e.target.value)} />
                </div>
                <div>
                  <label className="label" htmlFor="ch-cat">Category</label>
                  <input id="ch-cat" className="input" maxLength={60} value={challengeModal.form.category} onChange={(e) => updateCf('category', e.target.value)} />
                </div>
                <div>
                  <label className="label" htmlFor="ch-diff">Difficulty</label>
                  <select id="ch-diff" className="input" value={challengeModal.form.difficulty} onChange={(e) => updateCf('difficulty', e.target.value)}>
                    <option value="EASY">Easy</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="HARD">Hard</option>
                  </select>
                </div>
                <div>
                  <label className="label" htmlFor="ch-lang">Primary language</label>
                  <select id="ch-lang" className="input" value={challengeModal.form.primaryLanguage} onChange={(e) => updateCf('primaryLanguage', e.target.value)}>
                    <option value="java">Java</option>
                    <option value="python">Python</option>
                    <option value="cpp">C++</option>
                    <option value="javascript">JavaScript</option>
                  </select>
                </div>
                <div>
                  <label className="label" htmlFor="ch-points">Points</label>
                  <input id="ch-points" type="number" min="1" className="input" value={challengeModal.form.points} onChange={(e) => updateCf('points', e.target.value)} />
                </div>
                <div>
                  <label className="label" htmlFor="ch-skill">Skill (exact catalogue name, optional)</label>
                  <input id="ch-skill" className="input" list="skill-options" placeholder="e.g. Hashing & Collections" value={challengeModal.form.skill} onChange={(e) => updateCf('skill', e.target.value)} />
                  <datalist id="skill-options">{content.map((c) => <option key={c.skillId} value={c.skill} />)}</datalist>
                </div>
                <div className="sm:col-span-2">
                  <label className="label" htmlFor="ch-desc">Description *</label>
                  <textarea id="ch-desc" rows={4} className="input resize-y font-mono text-[13px]" required value={challengeModal.form.description} onChange={(e) => updateCf('description', e.target.value)} />
                </div>
                <div>
                  <label className="label" htmlFor="ch-in">Input format</label>
                  <textarea id="ch-in" rows={2} className="input resize-y text-sm" value={challengeModal.form.inputFormat} onChange={(e) => updateCf('inputFormat', e.target.value)} />
                </div>
                <div>
                  <label className="label" htmlFor="ch-out">Output format</label>
                  <textarea id="ch-out" rows={2} className="input resize-y text-sm" value={challengeModal.form.outputFormat} onChange={(e) => updateCf('outputFormat', e.target.value)} />
                </div>
                <div className="sm:col-span-2">
                  <label className="label" htmlFor="ch-starter">Starter code</label>
                  <textarea id="ch-starter" rows={5} className="input resize-y font-mono text-[13px]" value={challengeModal.form.starterCode} onChange={(e) => updateCf('starterCode', e.target.value)} />
                </div>
                <div className="sm:col-span-2">
                  <label className="label" htmlFor="ch-hint">Solution hint</label>
                  <textarea id="ch-hint" rows={2} className="input resize-y text-sm" value={challengeModal.form.solutionHint} onChange={(e) => updateCf('solutionHint', e.target.value)} />
                </div>
              </div>

              <div>
                <div className="flex items-center justify-between gap-2">
                  <h3 className="text-sm font-semibold text-slate-800 dark:text-slate-100">Test cases ({challengeModal.form.testCases.length})</h3>
                  <button type="button" className="btn-secondary !px-3 !py-1.5 text-xs" onClick={addTc}><Plus className="h-3.5 w-3.5" /> Add test case</button>
                </div>
                <p className="mt-1 text-[11px] text-slate-400">Every test case needs an expected output. Hidden test cases are used for grading but never shown to students.</p>
                <div className="mt-3 space-y-3">
                  {challengeModal.form.testCases.map((t, idx) => (
                    <div key={idx} className="rounded-xl border border-slate-200 p-3.5 dark:border-slate-700">
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-xs font-semibold text-slate-600 dark:text-slate-300">Test case {idx + 1}</span>
                        <div className="flex items-center gap-3">
                          <label className="flex items-center gap-1.5 text-xs text-slate-600 dark:text-slate-300">
                            <input type="checkbox" className="h-3.5 w-3.5 rounded border-slate-300 text-brand-600" checked={t.hidden} onChange={(e) => updateTc(idx, 'hidden', e.target.checked)} /> Hidden
                          </label>
                          <button type="button" className="text-xs text-rose-600 hover:underline disabled:opacity-40 dark:text-rose-400" disabled={challengeModal.form.testCases.length <= 1} onClick={() => removeTc(idx)}>Remove</button>
                        </div>
                      </div>
                      <div className="mt-2.5 grid gap-3 sm:grid-cols-2">
                        <div>
                          <label className="label !text-xs" htmlFor={`tc-in-${idx}`}>Input (stdin)</label>
                          <textarea id={`tc-in-${idx}`} rows={2} className="input resize-y font-mono text-xs" value={t.input} onChange={(e) => updateTc(idx, 'input', e.target.value)} />
                        </div>
                        <div>
                          <label className="label !text-xs" htmlFor={`tc-out-${idx}`}>Expected output (stdout) *</label>
                          <textarea id={`tc-out-${idx}`} rows={2} className="input resize-y font-mono text-xs" value={t.expectedOutput} onChange={(e) => updateTc(idx, 'expectedOutput', e.target.value)} />
                        </div>
                      </div>
                      <div className="mt-2">
                        <label className="label !text-xs" htmlFor={`tc-exp-${idx}`}>Explanation (optional, shown only if not hidden)</label>
                        <input id={`tc-exp-${idx}`} className="input !py-1.5 text-xs" value={t.explanation} onChange={(e) => updateTc(idx, 'explanation', e.target.value)} />
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            </div>
            <div className="flex justify-end gap-2 border-t border-slate-200 px-5 py-4 dark:border-slate-800">
              <button type="button" className="btn-secondary" onClick={() => setChallengeModal(null)}>Cancel</button>
              <button type="submit" className="btn-primary" disabled={savingChallenge}>
                {savingChallenge ? <Spinner className="h-4 w-4" /> : <Save className="h-4 w-4" />} {savingChallenge ? 'Saving…' : challengeModal.mode === 'create' ? 'Create challenge' : 'Save changes'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
