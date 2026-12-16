import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Award,
  Briefcase,
  CheckCircle2,
  ClipboardCheck,
  Copy,
  ExternalLink,
  Eye,
  EyeOff,
  Github,
  Globe,
  Linkedin,
  Lock,
  Mail,
  RefreshCw,
  Save,
  ShieldCheck,
  Sparkles,
  UserRound,
} from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { Alert, Badge, DemoBadge, EmptyState, PageHeader, PageLoader, ProgressBar, ScoreRing, StatusChip, Toggle } from '../components/ui.jsx';
import { CATEGORY_LABELS, formatDate, formatDateTime, scoreColor, titleCase } from '../lib/format.js';

export default function PortfolioPage() {
  const [portfolio, setPortfolio] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [editing, setEditing] = useState(false);
  const [saving, setSaving] = useState(false);
  const [form, setForm] = useState(null);
  const [formError, setFormError] = useState('');
  const [copied, setCopied] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get('/portfolio');
      setPortfolio(data);
    } catch (err) {
      setError(errorMessage(err, 'Unable to load your portfolio.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const publicUrl = useMemo(() => {
    if (!portfolio?.slug) return '';
    return `${window.location.origin}/portfolio/${portfolio.slug}`;
  }, [portfolio?.slug]);

  const startEdit = () => {
    setForm({
      headline: portfolio.headline || '',
      about: portfolio.about || '',
      githubUsername: portfolio.githubUsername || '',
      linkedinUrl: portfolio.linkedinUrl || '',
      publicVisible: portfolio.publicVisible,
      showEmail: portfolio.showEmail,
      showProjects: portfolio.showProjects,
      showScores: portfolio.showScores,
    });
    setFormError('');
    setEditing(true);
  };

  const save = async (e) => {
    e.preventDefault();
    if (!form.headline.trim()) {
      setFormError('A headline is required — it appears at the top of your public portfolio.');
      return;
    }
    setSaving(true);
    setFormError('');
    try {
      const { data } = await api.put('/portfolio', {
        headline: form.headline.trim(),
        about: form.about.trim(),
        githubUsername: form.githubUsername.trim(),
        linkedinUrl: form.linkedinUrl.trim(),
        publicVisible: form.publicVisible,
        showEmail: form.showEmail,
        showProjects: form.showProjects,
        showScores: form.showScores,
      });
      setPortfolio(data);
      setEditing(false);
      setNotice('Portfolio updated.');
    } catch (err) {
      setFormError(errorMessage(err, 'Unable to save your portfolio.'));
    } finally {
      setSaving(false);
    }
  };

  const copyLink = async () => {
    try {
      await navigator.clipboard.writeText(publicUrl);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      setNotice('Copy failed — select the link and copy it manually.');
    }
  };

  if (loading) return <PageLoader label="Loading your portfolio…" />;
  if (error && !portfolio) {
    return (
      <div className="space-y-4">
        <Alert tone="error" title="Could not load your portfolio">{error}</Alert>
        <button className="btn-primary" onClick={load}><RefreshCw className="h-4 w-4" /> Retry</button>
      </div>
    );
  }
  if (!portfolio) return null;

  const competencies = portfolio.verifiedCompetencies || [];
  const shownCompetencies = competencies.filter((s) => s.theoryEvidence > 0 || s.practicalEvidence > 0);
  const projects = portfolio.projects || [];
  const achievements = portfolio.achievements || [];
  const assessments = portfolio.assessments || [];

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        icon={UserRound}
        title="My Portfolio"
        subtitle="A verified portfolio built from your real platform activity. Choose exactly what becomes public — your scores, projects, email and visibility are all under your control."
        badge={portfolio.demo ? <DemoBadge>Demo student profile</DemoBadge> : null}
        actions={
          <>
            <button type="button" className="btn-secondary" onClick={load}><RefreshCw className="h-4 w-4" /> Refresh</button>
            {!editing && <button type="button" className="btn-primary" onClick={startEdit}><Save className="h-4 w-4" /> Edit portfolio</button>}
          </>
        }
      />

      {error && <Alert tone="error">{error}</Alert>}
      {notice && <Alert tone="success">{notice}</Alert>}

      {/* Visibility card */}
      <section className="card overflow-hidden">
        <div className="flex flex-col gap-4 p-6 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-start gap-3.5">
            <span className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl ${portfolio.publicVisible ? 'bg-emerald-50 text-emerald-600 dark:bg-emerald-500/15 dark:text-emerald-300' : 'bg-slate-100 text-slate-500 dark:bg-slate-800 dark:text-slate-300'}`}>
              {portfolio.publicVisible ? <Globe className="h-5 w-5" /> : <Lock className="h-5 w-5" />}
            </span>
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <h2 className="text-base font-semibold text-slate-900 dark:text-white">{portfolio.publicVisible ? 'Your portfolio is public' : 'Your portfolio is private'}</h2>
                <span className={`chip ${portfolio.publicVisible ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300' : 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300'}`}>
                  {portfolio.publicVisible ? 'Public' : 'Private'}
                </span>
              </div>
              <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
                {portfolio.publicVisible
                  ? 'Anyone with the link can view your headline, skills and achievements according to your sharing settings.'
                  : 'Only you can see this page. Turn on public visibility to get a shareable link for recruiters.'}
              </p>
              {portfolio.publicVisible && (
                <div className="mt-2.5 flex flex-wrap items-center gap-2">
                  <code className="break-all rounded-lg bg-slate-100 px-2.5 py-1 font-mono text-xs text-slate-700 dark:bg-slate-800 dark:text-slate-300">{publicUrl}</code>
                  <button type="button" className="btn-ghost !px-2 !py-1 text-xs" onClick={copyLink}>{copied ? 'Copied!' : <><Copy className="h-3 w-3" /> Copy</>}</button>
                  <Link to={`/portfolio/${portfolio.slug}`} className="link inline-flex items-center gap-1 text-xs">Open public view <ExternalLink className="h-3 w-3" /></Link>
                </div>
              )}
            </div>
          </div>
          {!editing && (
            <button type="button" className="btn-secondary shrink-0" onClick={startEdit}>
              {portfolio.publicVisible ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />} Sharing settings
            </button>
          )}
        </div>
      </section>

      {editing ? (
        <form onSubmit={save} className="card space-y-6 p-6">
          <div>
            <h2 className="section-title">Edit portfolio</h2>
            <p className="muted mt-0.5">Profile details such as name, degree and college are managed in Settings.</p>
          </div>
          {formError && <Alert tone="error">{formError}</Alert>}

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="label" htmlFor="pf-headline">Headline *</label>
              <input id="pf-headline" className="input" maxLength={200} placeholder="e.g. Java Full Stack Developer · B.Tech CSE" value={form.headline} onChange={(e) => setForm((f) => ({ ...f, headline: e.target.value }))} required />
            </div>
            <div className="sm:col-span-2">
              <label className="label" htmlFor="pf-about">About me</label>
              <textarea id="pf-about" rows={5} maxLength={3000} className="input resize-y" placeholder="A short summary of your background, interests and what you are looking for." value={form.about} onChange={(e) => setForm((f) => ({ ...f, about: e.target.value }))} />
            </div>
            <div>
              <label className="label" htmlFor="pf-github">GitHub username</label>
              <input id="pf-github" className="input" maxLength={120} placeholder="e.g. ananya-dev" value={form.githubUsername} onChange={(e) => setForm((f) => ({ ...f, githubUsername: e.target.value }))} />
            </div>
            <div>
              <label className="label" htmlFor="pf-linkedin">LinkedIn URL</label>
              <input id="pf-linkedin" className="input" maxLength={300} placeholder="https://www.linkedin.com/in/…" value={form.linkedinUrl} onChange={(e) => setForm((f) => ({ ...f, linkedinUrl: e.target.value }))} />
            </div>
          </div>

          <div>
            <h3 className="mb-3 text-sm font-semibold text-slate-900 dark:text-white">Public sharing</h3>
            <div className="space-y-4 rounded-2xl border border-slate-200 p-4 dark:border-slate-700">
              <Toggle checked={form.publicVisible} onChange={(v) => setForm((f) => ({ ...f, publicVisible: v }))} label="Public portfolio" description="When off, the public link returns 404 for everyone." />
              <Toggle checked={form.showEmail} onChange={(v) => setForm((f) => ({ ...f, showEmail: v }))} label="Show email address" description="Display your email on the public page so recruiters can contact you." />
              <Toggle checked={form.showProjects} onChange={(v) => setForm((f) => ({ ...f, showProjects: v }))} label="Show projects" description="Include evaluated and in-progress projects in the public view." />
              <Toggle checked={form.showScores} onChange={(v) => setForm((f) => ({ ...f, showScores: v }))} label="Show verified scores" description="Include your readiness score, verified competencies and assessment history." />
            </div>
          </div>

          <div className="flex flex-col-reverse gap-2 border-t border-slate-100 pt-4 dark:border-slate-800 sm:flex-row sm:justify-end">
            <button type="button" className="btn-secondary" onClick={() => setEditing(false)}>Cancel</button>
            <button type="submit" className="btn-primary" disabled={saving}>
              {saving ? <RefreshCw className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />} {saving ? 'Saving…' : 'Save portfolio'}
            </button>
          </div>
        </form>
      ) : (
        <>
          {/* Hero preview */}
          <section className="card overflow-hidden">
            <div className="h-24 bg-gradient-to-r from-brand-600 via-brand-700 to-violet-700" />
            <div className="px-6 pb-6">
              <div className="-mt-10 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
                <div className="flex items-end gap-4">
                  <div className="flex h-20 w-20 shrink-0 items-center justify-center rounded-2xl bg-white text-2xl font-bold text-brand-700 shadow-lg ring-4 ring-white dark:bg-slate-900 dark:text-brand-300 dark:ring-slate-900">
                    {(portfolio.fullName || 'S').split(' ').map((p) => p[0]).slice(0, 2).join('').toUpperCase()}
                  </div>
                  <div className="pb-1">
                    <h1 className="text-xl font-bold tracking-tight text-slate-900 dark:text-white">{portfolio.fullName}</h1>
                    <p className="text-sm text-slate-600 dark:text-slate-400">{portfolio.headline || 'No headline yet — add one via Edit portfolio.'}</p>
                  </div>
                </div>
                <div className="flex flex-wrap gap-1.5 pb-1">
                  {portfolio.githubUsername && (
                    <a href={`https://github.com/${portfolio.githubUsername}`} target="_blank" rel="noreferrer" className="btn-secondary !px-3 !py-1.5 text-xs"><Github className="h-3.5 w-3.5" /> {portfolio.githubUsername}</a>
                  )}
                  {portfolio.linkedinUrl && (
                    <a href={portfolio.linkedinUrl} target="_blank" rel="noreferrer" className="btn-secondary !px-3 !py-1.5 text-xs"><Linkedin className="h-3.5 w-3.5" /> LinkedIn</a>
                  )}
                </div>
              </div>

              <div className="mt-5 flex flex-wrap items-center gap-x-5 gap-y-1.5 text-sm text-slate-600 dark:text-slate-400">
                {[portfolio.degree, portfolio.branch, portfolio.college].filter(Boolean).length > 0 && (
                  <span>{[portfolio.degree, portfolio.branch].filter(Boolean).join(' · ')}{portfolio.college ? ` — ${portfolio.college}` : ''}</span>
                )}
                {portfolio.semester && <span>Semester {portfolio.semester}</span>}
                {portfolio.cgpa != null && <span>CGPA {portfolio.cgpa}</span>}
                {portfolio.showEmail && <span className="inline-flex items-center gap-1"><Mail className="h-3.5 w-3.5" /> {portfolio.email}</span>}
              </div>
              {portfolio.careerGoal && (
                <p className="mt-2 text-sm"><span className="font-semibold text-slate-700 dark:text-slate-300">Career goal:</span> <span className="text-slate-600 dark:text-slate-400">{portfolio.careerGoal}</span></p>
              )}
              {portfolio.about && <p className="mt-4 max-w-3xl whitespace-pre-wrap text-sm leading-relaxed text-slate-600 dark:text-slate-400">{portfolio.about}</p>}
              {(portfolio.programmingLanguages || []).length > 0 && (
                <div className="mt-4 flex flex-wrap items-center gap-1.5">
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
              <p className="mt-4 text-[11px] text-slate-400">Last updated {formatDateTime(portfolio.updatedAt)}{portfolio.demo ? ' · seeded demo portfolio' : ''}</p>
            </div>
          </section>

          {/* Scores + competencies */}
          <div className="grid gap-5 lg:grid-cols-3">
            <section className="card p-6">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <h2 className="section-title">Verified readiness</h2>
                  <p className="muted mt-0.5">Derived from recorded platform evidence only.</p>
                </div>
                <ShieldCheck className="h-5 w-5 text-brand-500" />
              </div>
              <div className="mt-5 flex flex-col items-center">
                <ScoreRing value={portfolio.readinessScore} size={140} stroke={11} />
                <div className="mt-4 w-full space-y-2">
                  <div className="flex items-center justify-between rounded-xl bg-slate-50 px-3.5 py-2.5 text-sm dark:bg-slate-800/60">
                    <span className="text-slate-600 dark:text-slate-400">Portfolio visibility</span>
                    <span className={`chip ${portfolio.publicVisible ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300' : 'bg-slate-200 text-slate-600 dark:bg-slate-700 dark:text-slate-300'}`}>{portfolio.publicVisible ? 'Public' : 'Private'}</span>
                  </div>
                  {[
                    ['Email', portfolio.showEmail],
                    ['Projects', portfolio.showProjects],
                    ['Scores', portfolio.showScores],
                  ].map(([label, on]) => (
                    <div key={label} className="flex items-center justify-between rounded-xl bg-slate-50 px-3.5 py-2 text-xs dark:bg-slate-800/60">
                      <span className="text-slate-600 dark:text-slate-400">Show {label.toLowerCase()} publicly</span>
                      <span className={on ? 'font-semibold text-emerald-600 dark:text-emerald-400' : 'font-semibold text-slate-400'}>{on ? 'Yes' : 'No'}</span>
                    </div>
                  ))}
                </div>
              </div>
            </section>

            <section className="card p-6 lg:col-span-2">
              <h2 className="section-title">Verified competencies</h2>
              <p className="muted mt-0.5">Skills with real evidence recorded on the platform. No self-reported ratings.</p>
              {shownCompetencies.length === 0 ? (
                <EmptyState className="mt-4" icon={Sparkles} title="No verified competencies yet" description="Complete an assessment or a practical activity to build evidence." />
              ) : (
                <div className="mt-4 grid gap-x-8 gap-y-3.5 sm:grid-cols-2">
                  {shownCompetencies.map((s) => (
                    <div key={s.skillId}>
                      <div className="mb-1 flex items-center justify-between gap-2 text-sm">
                        <span className="truncate font-medium text-slate-700 dark:text-slate-300">{s.name}</span>
                        <span className="flex shrink-0 items-center gap-2">
                          <span className={`text-xs font-semibold tabular-nums ${scoreColor(s.practicalScore)}`}>{s.practicalScore}</span>
                        </span>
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

          {/* Projects + achievements + assessments */}
          <div className="grid gap-5 lg:grid-cols-3">
            <section className="card p-6 lg:col-span-2">
              <h2 className="section-title flex items-center gap-2"><Briefcase className="h-4 w-4 text-violet-500" /> Projects ({projects.length})</h2>
              <p className="muted mt-0.5">Generated projects and their evaluated outcomes.</p>
              {projects.length === 0 ? (
                <EmptyState className="mt-4" icon={Briefcase} title="No projects yet" description="Generate and evaluate a project in the Project Engine to showcase it here." />
              ) : (
                <div className="mt-4 space-y-3">
                  {projects.map((p) => (
                    <div key={p.id} className="card-muted p-4">
                      <div className="flex flex-wrap items-start justify-between gap-2">
                        <div>
                          <p className="text-sm font-semibold text-slate-800 dark:text-slate-100">{p.title}</p>
                          <div className="mt-1 flex flex-wrap items-center gap-1.5 text-[11px]">
                            <Badge>{CATEGORY_LABELS[p.category] || titleCase(p.category)}</Badge>
                            <Badge tone={p.difficulty}>{titleCase(p.difficulty)}</Badge>
                            {p.completed ? <Badge tone="COMPLETED">Completed</Badge> : <StatusChip status={p.status} />}
                          </div>
                        </div>
                        {p.evaluationScore != null && (
                          <div className="text-right">
                            <p className={`text-lg font-bold tabular-nums ${scoreColor(p.evaluationScore)}`}>{p.evaluationScore}</p>
                            <p className="text-[10px] uppercase tracking-wide text-slate-400">eval score</p>
                          </div>
                        )}
                      </div>
                      {!p.completed && <div className="mt-3"><ProgressBar value={p.progressPercent} showLabel /></div>}
                      <div className="mt-3 flex flex-wrap gap-2">
                        {p.githubUrl && <a href={p.githubUrl} target="_blank" rel="noreferrer" className="link inline-flex items-center gap-1 text-xs"><Github className="h-3.5 w-3.5" /> Repository <ExternalLink className="h-3 w-3" /></a>}
                        {p.deploymentUrl && <a href={p.deploymentUrl} target="_blank" rel="noreferrer" className="link inline-flex items-center gap-1 text-xs"><Globe className="h-3.5 w-3.5" /> Live demo <ExternalLink className="h-3 w-3" /></a>}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </section>

            <div className="space-y-5">
              <section className="card p-6">
                <h2 className="section-title flex items-center gap-2"><Award className="h-4 w-4 text-amber-500" /> Achievements</h2>
                {achievements.length === 0 ? (
                  <p className="mt-3 muted">Complete assessments, projects and simulations to earn achievements.</p>
                ) : (
                  <ul className="mt-3 space-y-3">
                    {achievements.map((a, i) => (
                      <li key={i} className="flex gap-3">
                        <span className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-amber-50 text-amber-600 dark:bg-amber-500/15 dark:text-amber-300"><Award className="h-4 w-4" /></span>
                        <div className="min-w-0">
                          <p className="text-sm font-semibold text-slate-800 dark:text-slate-100">{a.title}</p>
                          <p className="text-xs leading-relaxed text-slate-500 dark:text-slate-400">{a.description}</p>
                          <p className="mt-0.5 text-[11px] text-slate-400">{formatDate(a.date)} · {titleCase(a.type)}</p>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </section>

              <section className="card p-6">
                <h2 className="section-title flex items-center gap-2"><ClipboardCheck className="h-4 w-4 text-brand-500" /> Assessments</h2>
                {assessments.length === 0 ? (
                  <p className="mt-3 muted">No completed assessments yet.</p>
                ) : (
                  <ul className="mt-3 space-y-2.5">
                    {assessments.map((a) => (
                      <li key={a.id} className="flex items-center justify-between gap-3 rounded-xl bg-slate-50 px-3.5 py-2.5 text-sm dark:bg-slate-800/60">
                        <div>
                          <p className="font-medium text-slate-800 dark:text-slate-100">{titleCase(a.type)}</p>
                          <p className="text-[11px] text-slate-400">{formatDate(a.completedAt)}</p>
                        </div>
                        <div className="text-right text-xs">
                          <p className="text-slate-500 dark:text-slate-400">T <span className="font-semibold text-slate-700 dark:text-slate-200">{a.theoryScore}</span> · P <span className="font-semibold text-slate-700 dark:text-slate-200">{a.practicalScore}</span></p>
                          <p className={a.gapScore >= 20 ? 'text-rose-600 dark:text-rose-400' : 'text-emerald-600 dark:text-emerald-400'}>gap {a.gapScore}</p>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </section>
            </div>
          </div>

          <Alert tone="info">
            <CheckCircle2 className="mr-1.5 inline h-4 w-4" /> The public page hides your email, projects, scores and assessments according to the toggles above. Private
            portfolios return a 404 to anyone else. <Link to="/settings" className="link">Update profile details in Settings</Link>.
          </Alert>
        </>
      )}
    </div>
  );
}
