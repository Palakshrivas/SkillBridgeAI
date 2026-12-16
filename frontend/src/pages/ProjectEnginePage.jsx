import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  ArrowRight,
  BookOpen,
  Briefcase,
  CheckCircle2,
  ChevronDown,
  Circle,
  Clock,
  Database,
  ExternalLink,
  FileCheck2,
  Github,
  Layers,
  ListChecks,
  Plus,
  RefreshCw,
  Rocket,
  Send,
  Sparkles,
  Target,
  TestTube2,
  X,
} from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { usePlatform } from '../context/PlatformContext.jsx';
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
import { CATEGORY_LABELS, PROJECT_CATEGORIES, formatDate, formatDateTime, titleCase } from '../lib/format.js';

const NEXT_MILESTONE = { PENDING: 'IN_PROGRESS', IN_PROGRESS: 'COMPLETED' };
const MILESTONE_BUTTON = { PENDING: 'Start milestone', IN_PROGRESS: 'Mark complete' };

function RequirementList({ title, icon: Icon, items, ordered = false }) {
  if (!items || items.length === 0) return null;
  return (
    <div>
      <h3 className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
        <Icon className="h-3.5 w-3.5" /> {title}
      </h3>
      {ordered ? (
        <ol className="mt-2 space-y-1.5 text-sm text-slate-700 dark:text-slate-300">
          {items.map((item, i) => (
            <li key={i} className="flex gap-2.5">
              <span className="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-slate-100 text-[10px] font-bold text-slate-600 dark:bg-slate-800 dark:text-slate-300">{i + 1}</span>
              <span className="leading-relaxed">{item}</span>
            </li>
          ))}
        </ol>
      ) : (
        <ul className="mt-2 space-y-1.5 text-sm text-slate-700 dark:text-slate-300">
          {items.map((item, i) => (
            <li key={i} className="flex gap-2.5"><span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-brand-500" /><span className="leading-relaxed">{item}</span></li>
          ))}
        </ul>
      )}
    </div>
  );
}

function CoverageList({ coverage }) {
  if (!coverage || coverage.length === 0) return null;
  return (
    <ul className="space-y-2">
      {coverage.map((c, i) => {
        const done = c.status === 'EVIDENCED';
        const partial = c.status === 'PARTIAL';
        return (
          <li key={i} className={`rounded-xl border px-3.5 py-2.5 text-xs ${done ? 'border-emerald-200 bg-emerald-50/60 dark:border-emerald-500/30 dark:bg-emerald-500/10' : partial ? 'border-amber-200 bg-amber-50/60 dark:border-amber-500/30 dark:bg-amber-500/10' : 'border-slate-200 bg-slate-50/60 dark:border-slate-700 dark:bg-slate-800/40'}`}>
            <div className="flex items-start gap-2">
              {done ? <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600 dark:text-emerald-400" /> : partial ? <Clock className="mt-0.5 h-4 w-4 shrink-0 text-amber-600 dark:text-amber-400" /> : <Circle className="mt-0.5 h-4 w-4 shrink-0 text-slate-400" />}
              <div className="min-w-0 flex-1">
                <p className="font-semibold text-slate-800 dark:text-slate-100">{c.requirement}</p>
                <p className="mt-0.5 text-slate-500 dark:text-slate-400">{c.evidence}</p>
              </div>
              <span className={`chip shrink-0 ${done ? 'bg-emerald-100 text-emerald-700 dark:bg-emerald-500/15 dark:text-emerald-300' : partial ? 'bg-amber-100 text-amber-700 dark:bg-amber-500/15 dark:text-amber-300' : 'bg-slate-100 text-slate-500 dark:bg-slate-800 dark:text-slate-400'}`}>
                {titleCase(c.status)}
              </span>
            </div>
          </li>
        );
      })}
    </ul>
  );
}

export default function ProjectEnginePage() {
  const { aiLive } = usePlatform();
  const [tab, setTab] = useState('mine');
  const [mine, setMine] = useState([]);
  const [templates, setTemplates] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const [detail, setDetail] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [updatingMilestone, setUpdatingMilestone] = useState(null);
  const [starting, setStarting] = useState(false);

  const [showGenerate, setShowGenerate] = useState(false);
  const [genForm, setGenForm] = useState({ category: '', difficulty: '', careerInterest: '', preferredTechnologies: '', customIdea: '' });
  const [generating, setGenerating] = useState(false);

  const [submitForm, setSubmitForm] = useState({ githubUrl: '', documentationUrl: '', deploymentUrl: '', notes: '' });
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState('');
  const [evaluation, setEvaluation] = useState(null);
  const [evaluatingId, setEvaluatingId] = useState(null);
  const [showSubmit, setShowSubmit] = useState(false);
  const [openSubmissionId, setOpenSubmissionId] = useState(null);

  const loadLists = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [m, t] = await Promise.all([api.get('/projects'), api.get('/projects/templates')]);
      setMine(m.data || []);
      setTemplates(t.data || []);
    } catch (err) {
      setError(errorMessage(err, 'Unable to load projects.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadLists();
  }, [loadLists]);

  const openProject = useCallback(async (id, { fromTemplate = false } = {}) => {
    setDetail(null);
    setDetailLoading(true);
    setError('');
    setNotice('');
    setEvaluation(null);
    setSubmitError('');
    setShowSubmit(false);
    setOpenSubmissionId(null);
    setSubmitForm({ githubUrl: '', documentationUrl: '', deploymentUrl: '', notes: '' });
    try {
      const { data } = await api.get(`/projects/${id}`);
      setDetail(data);
      if (data.latestSubmission) {
        setEvaluation({
          submission: data.latestSubmission,
          score: data.latestSubmission.aiScore ?? 0,
          feedback: data.latestSubmission.aiFeedback,
          coverage: data.latestSubmission.requirementCoverage || [],
          actionItems: [],
          aiGenerated: !data.latestSubmission.demo,
          demo: data.latestSubmission.demo,
          notice: null,
        });
      }
      setTab(fromTemplate ? 'templates' : 'mine');
    } catch (err) {
      setError(errorMessage(err, 'Unable to open the project.'));
    } finally {
      setDetailLoading(false);
    }
  }, []);

  const generate = async (e) => {
    e.preventDefault();
    setGenerating(true);
    setError('');
    setNotice('');
    try {
      const payload = {
        category: genForm.category || null,
        difficulty: genForm.difficulty || null,
        careerInterest: genForm.careerInterest.trim() || null,
        preferredTechnologies: genForm.preferredTechnologies.split(',').map((s) => s.trim()).filter(Boolean),
        customIdea: genForm.customIdea.trim() || null,
      };
      const { data } = await api.post('/projects/generate', payload);
      setShowGenerate(false);
      setGenForm({ category: '', difficulty: '', careerInterest: '', preferredTechnologies: '', customIdea: '' });
      await loadLists();
      setTab('mine');
      setDetail(data);
      setEvaluation(null);
      setNotice(
        data.demo
          ? 'Project blueprint created from the curated library and adapted to your profile. Live AI generation is not configured, so this blueprint is labelled as demo (aiGenerated=false).'
          : 'Project generated by the configured AI provider and tailored to your skill gaps.',
      );
    } catch (err) {
      setError(errorMessage(err, 'Unable to generate a project. Please try again.'));
    } finally {
      setGenerating(false);
    }
  };

  const startProject = async () => {
    if (!detail) return;
    setStarting(true);
    setError('');
    try {
      const { data } = await api.post(`/projects/${detail.id}/start`);
      setDetail(data);
      await loadLists();
    } catch (err) {
      setError(errorMessage(err, 'Unable to start the project.'));
    } finally {
      setStarting(false);
    }
  };

  const updateMilestone = async (milestone, status) => {
    setUpdatingMilestone(milestone.id);
    setError('');
    try {
      await api.patch(`/project-milestones/${milestone.id}`, { status });
      const { data } = await api.get(`/projects/${detail.id}`);
      setDetail(data);
      await loadLists();
    } catch (err) {
      setError(errorMessage(err, 'Unable to update the milestone.'));
    } finally {
      setUpdatingMilestone(null);
    }
  };

  const submitProject = async (e) => {
    e.preventDefault();
    setSubmitError('');
    if (!submitForm.githubUrl.trim() || !/^https?:\/\//.test(submitForm.githubUrl.trim())) {
      setSubmitError('Enter your GitHub repository URL starting with http:// or https://');
      return;
    }
    setSubmitting(true);
    try {
      const payload = {
        githubUrl: submitForm.githubUrl.trim(),
        documentationUrl: submitForm.documentationUrl.trim(),
        deploymentUrl: submitForm.deploymentUrl.trim(),
        notes: submitForm.notes.trim(),
      };
      const { data } = await api.post(`/projects/${detail.id}/submit`, payload);
      setEvaluation(data);
      setShowSubmit(false);
      setNotice(data.notice || 'Project submitted and evaluated.');
      const { data: refreshed } = await api.get(`/projects/${detail.id}`);
      setDetail(refreshed);
      await loadLists();
    } catch (err) {
      setSubmitError(errorMessage(err, 'Unable to submit the project.'));
    } finally {
      setSubmitting(false);
    }
  };

  const evaluateExisting = async (submissionId) => {
    setEvaluatingId(submissionId);
    setError('');
    try {
      const { data } = await api.post(`/projects/${detail.id}/submissions/${submissionId}/evaluate`);
      setEvaluation(data);
      const { data: refreshed } = await api.get(`/projects/${detail.id}`);
      setDetail(refreshed);
      await loadLists();
    } catch (err) {
      setError(errorMessage(err, 'Unable to re-evaluate the submission.'));
    } finally {
      setEvaluatingId(null);
    }
  };

  const activeList = tab === 'mine' ? mine : templates;
  const completedMilestones = (detail?.milestones || []).filter((m) => m.status === 'COMPLETED').length;

  // ------------------------------------------------------------------ detail view
  if (detailLoading) return <PageLoader label="Loading project workspace…" />;

  if (detail) {
    const isTemplate = detail.template;
    const history = detail.submissions || [];
    return (
      <div className="space-y-5 animate-fade-in">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <button type="button" className="btn-secondary !py-2 text-xs" onClick={() => { setDetail(null); setEvaluation(null); loadLists(); }}>
            <ArrowLeft className="h-4 w-4" /> Back to projects
          </button>
          <div className="flex flex-wrap items-center gap-2">
            <Badge tone={detail.difficulty}>{titleCase(detail.difficulty)}</Badge>
            <Badge>{CATEGORY_LABELS[detail.category] || titleCase(detail.category)}</Badge>
            <StatusChip status={detail.status} />
            {isTemplate && <Badge>Library template</Badge>}
            {detail.demo && <DemoBadge>Demo blueprint</DemoBadge>}
            {detail.aiGenerated ? <Badge tone="STRONG"><Sparkles className="h-3 w-3" /> AI-generated</Badge> : null}
          </div>
        </div>

        {error && <Alert tone="error">{error}</Alert>}
        {notice && <Alert tone="info">{notice}</Alert>}

        <div className="grid gap-5 xl:grid-cols-3">
          {/* Main column */}
          <div className="space-y-5 xl:col-span-2">
            <section className="card p-6">
              <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">{detail.title}</h1>
              <div className="mt-4">
                <h2 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Problem statement</h2>
                <p className="mt-1.5 whitespace-pre-wrap text-sm leading-relaxed text-slate-700 dark:text-slate-300">{detail.problemStatement}</p>
              </div>
              {detail.businessUseCase && (
                <div className="mt-4">
                  <h2 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Business use case</h2>
                  <p className="mt-1.5 whitespace-pre-wrap text-sm leading-relaxed text-slate-700 dark:text-slate-300">{detail.businessUseCase}</p>
                </div>
              )}
              {(detail.technologies || []).length > 0 && (
                <div className="mt-4 flex flex-wrap gap-1.5">
                  {detail.technologies.map((t) => <span key={t} className="chip bg-brand-50 text-brand-700 dark:bg-brand-500/15 dark:text-brand-300">{t}</span>)}
                </div>
              )}

              <div className="mt-6 grid gap-6 lg:grid-cols-2">
                <RequirementList title="Functional requirements" icon={ListChecks} items={detail.functionalRequirements} ordered />
                <RequirementList title="Non-functional requirements" icon={Layers} items={detail.nonFunctionalRequirements} />
                <RequirementList title="Database schema" icon={Database} items={detail.databaseSchema} />
                <RequirementList title="API endpoints" icon={ExternalLink} items={detail.apiEndpoints} />
                <RequirementList title="Testing requirements" icon={TestTube2} items={detail.testingRequirements} />
                <RequirementList title="Deployment requirements" icon={Rocket} items={detail.deploymentRequirements} />
              </div>

              {(detail.evaluationCriteria || []).length > 0 && (
                <div className="mt-6 rounded-xl bg-slate-50 p-4 dark:bg-slate-800/50">
                  <h3 className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-slate-500"><Target className="h-3.5 w-3.5" /> Evaluation criteria</h3>
                  <div className="mt-2 flex flex-wrap gap-1.5">
                    {detail.evaluationCriteria.map((c) => <span key={c} className="chip bg-white text-slate-700 ring-1 ring-slate-200 dark:bg-slate-900 dark:text-slate-300 dark:ring-slate-700">{c}</span>)}
                  </div>
                </div>
              )}
            </section>

            {/* Submission history */}
            {!isTemplate && history.length > 0 && (
              <section className="card p-6">
                <h2 className="section-title flex items-center gap-2"><FileCheck2 className="h-4 w-4 text-brand-500" /> Submission history</h2>
                <p className="muted mt-0.5">Every submission is scored deterministically and re-evaluation is always available.</p>
                <ul className="mt-4 space-y-3">
                  {[...history].reverse().map((sub) => (
                    <li key={sub.id} className="card-muted p-4">
                      <div className="flex flex-wrap items-start justify-between gap-3">
                        <div className="min-w-0">
                          <div className="flex flex-wrap items-center gap-1.5">
                            <StatusChip status={sub.status} />
                            {sub.aiScore != null && <Badge tone={sub.aiScore >= 70 ? 'STRONG' : sub.aiScore >= 50 ? 'DEVELOPING' : 'WEAK'}>{sub.aiScore} / 100</Badge>}
                            {sub.demo && <DemoBadge>Demo evaluation</DemoBadge>}
                            <span className="text-xs text-slate-400">{formatDateTime(sub.submittedAt)}</span>
                          </div>
                          <div className="mt-2 flex flex-wrap gap-3 text-xs">
                            <a href={sub.githubUrl} target="_blank" rel="noreferrer" className="link inline-flex items-center gap-1"><Github className="h-3.5 w-3.5" /> Repository <ExternalLink className="h-3 w-3" /></a>
                            {sub.documentationUrl && <a href={sub.documentationUrl} target="_blank" rel="noreferrer" className="link inline-flex items-center gap-1"><BookOpen className="h-3.5 w-3.5" /> Docs <ExternalLink className="h-3 w-3" /></a>}
                            {sub.deploymentUrl && <a href={sub.deploymentUrl} target="_blank" rel="noreferrer" className="link inline-flex items-center gap-1"><Rocket className="h-3.5 w-3.5" /> Deployment <ExternalLink className="h-3 w-3" /></a>}
                          </div>
                        </div>
                        <div className="flex shrink-0 items-center gap-2">
                          <button
                            type="button"
                            className="btn-ghost !px-2.5 !py-1.5 text-xs"
                            onClick={() => setOpenSubmissionId(openSubmissionId === sub.id ? null : sub.id)}
                          >
                            {openSubmissionId === sub.id ? 'Hide' : 'Details'} <ChevronDown className={`h-3.5 w-3.5 transition ${openSubmissionId === sub.id ? 'rotate-180' : ''}`} />
                          </button>
                          <button
                            type="button"
                            className="btn-secondary !px-3 !py-1.5 text-xs"
                            disabled={evaluatingId === sub.id}
                            onClick={() => { evaluateExisting(sub.id); }}
                          >
                            <RefreshCw className={`h-3.5 w-3.5 ${evaluatingId === sub.id ? 'animate-spin' : ''}`} /> Re-evaluate
                          </button>
                        </div>
                      </div>
                      {openSubmissionId === sub.id && (
                        <div className="mt-3 space-y-3 border-t border-slate-200 pt-3 dark:border-slate-700">
                          {sub.notes && (
                            <div>
                              <p className="text-[11px] font-semibold uppercase tracking-wide text-slate-400">Submitted notes</p>
                              <p className="mt-1 whitespace-pre-wrap text-sm text-slate-600 dark:text-slate-400">{sub.notes}</p>
                            </div>
                          )}
                          {sub.aiFeedback && (
                            <div>
                              <p className="text-[11px] font-semibold uppercase tracking-wide text-slate-400">Evaluation feedback {sub.demo ? '(demo engine)' : ''}</p>
                              <div className="mt-1"><RichText text={sub.aiFeedback} className="text-slate-600 dark:text-slate-400" /></div>
                            </div>
                          )}
                          <CoverageList coverage={sub.requirementCoverage} />
                        </div>
                      )}
                    </li>
                  ))}
                </ul>
              </section>
            )}
          </div>

          {/* Sidebar column */}
          <div className="space-y-5">
            <section className="card p-6">
              <div className="flex items-center justify-between gap-3">
                <h2 className="section-title">Milestones</h2>
                <Badge>{completedMilestones}/{detail.milestones?.length || 0}</Badge>
              </div>
              <div className="mt-4 flex items-center gap-4">
                <ScoreRing value={detail.progressPercent} size={92} stroke={9} />
                <div className="min-w-0 flex-1">
                  <p className="text-sm font-semibold text-slate-800 dark:text-slate-100">{detail.progressPercent}% complete</p>
                  <p className="mt-0.5 text-xs leading-relaxed text-slate-500 dark:text-slate-400">Weighted by milestone importance. Completing milestones is evidence of delivery.</p>
                </div>
              </div>
              <ol className="mt-5 space-y-2.5">
                {(detail.milestones || []).map((m) => {
                  const done = m.status === 'COMPLETED';
                  const inProgress = m.status === 'IN_PROGRESS';
                  const busy = updatingMilestone === m.id;
                  return (
                    <li key={m.id} className={`rounded-xl border p-3.5 ${done ? 'border-emerald-200 bg-emerald-50/50 dark:border-emerald-500/30 dark:bg-emerald-500/10' : inProgress ? 'border-sky-200 bg-sky-50/50 dark:border-sky-500/30 dark:bg-sky-500/10' : 'border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-900'}`}>
                      <div className="flex items-start gap-2.5">
                        {done ? <CheckCircle2 className="mt-0.5 h-[18px] w-[18px] shrink-0 text-emerald-600 dark:text-emerald-400" /> : <Circle className={`mt-0.5 h-[18px] w-[18px] shrink-0 ${inProgress ? 'text-sky-500' : 'text-slate-300 dark:text-slate-600'}`} />}
                        <div className="min-w-0 flex-1">
                          <div className="flex items-start justify-between gap-2">
                            <p className={`text-sm font-semibold ${done ? 'text-slate-700 dark:text-slate-200' : 'text-slate-800 dark:text-slate-100'}`}>{m.orderIndex + 1}. {m.title}</p>
                            <span className="shrink-0 text-[11px] font-medium text-slate-400">{m.weightPercent}%</span>
                          </div>
                          <p className="mt-1 text-xs leading-relaxed text-slate-500 dark:text-slate-400">{m.description}</p>
                          <div className="mt-2 flex flex-wrap items-center gap-2">
                            <StatusChip status={m.status} />
                            {done && m.completedAt && <span className="text-[11px] text-slate-400">Completed {formatDate(m.completedAt)}</span>}
                          </div>
                          {!isTemplate && !done && NEXT_MILESTONE[m.status] && (
                            <div className="mt-2.5 flex flex-wrap gap-2">
                              <button
                                type="button"
                                className="btn-secondary !px-3 !py-1.5 text-xs"
                                disabled={busy}
                                onClick={() => updateMilestone(m, NEXT_MILESTONE[m.status])}
                              >
                                {busy ? 'Saving…' : MILESTONE_BUTTON[m.status]}
                              </button>
                              {inProgress && (
                                <button type="button" className="btn-ghost !px-2.5 !py-1.5 text-xs" disabled={busy} onClick={() => updateMilestone(m, 'PENDING')}>
                                  Reset
                                </button>
                              )}
                            </div>
                          )}
                        </div>
                      </div>
                    </li>
                  );
                })}
              </ol>
              {isTemplate && (
                <p className="mt-4 rounded-lg bg-amber-50 px-3 py-2 text-[11px] leading-relaxed text-amber-800 dark:bg-amber-500/10 dark:text-amber-300">
                  This is a library template. Generate your own copy from the Project Engine to track milestones, submit and evaluate it.
                </p>
              )}
            </section>

            {/* Start / Submit */}
            {!isTemplate && (
              <section className="card p-6">
                <h2 className="section-title flex items-center gap-2"><Send className="h-4 w-4 text-brand-500" /> Submit for evaluation</h2>
                {detail.status === 'GENERATED' && (
                  <div className="mt-3">
                    <p className="text-sm leading-relaxed text-slate-600 dark:text-slate-400">Start the project to move it into progress and begin ticking off milestones.</p>
                    <button type="button" className="btn-primary mt-3 w-full" onClick={startProject} disabled={starting}>
                      <Rocket className="h-4 w-4" /> {starting ? 'Starting…' : 'Start project'}
                    </button>
                  </div>
                )}
                <form onSubmit={submitProject} className="mt-4 space-y-3">
                  {submitError && <Alert tone="error">{submitError}</Alert>}
                  <div>
                    <label className="label" htmlFor="proj-github">GitHub repository URL *</label>
                    <input id="proj-github" className="input" placeholder="https://github.com/you/project" value={submitForm.githubUrl} onChange={(e) => setSubmitForm((f) => ({ ...f, githubUrl: e.target.value }))} required />
                  </div>
                  <div>
                    <label className="label" htmlFor="proj-docs">Documentation URL (optional)</label>
                    <input id="proj-docs" className="input" placeholder="https://…" value={submitForm.documentationUrl} onChange={(e) => setSubmitForm((f) => ({ ...f, documentationUrl: e.target.value }))} />
                  </div>
                  <div>
                    <label className="label" htmlFor="proj-deploy">Deployment URL (optional)</label>
                    <input id="proj-deploy" className="input" placeholder="https://…" value={submitForm.deploymentUrl} onChange={(e) => setSubmitForm((f) => ({ ...f, deploymentUrl: e.target.value }))} />
                  </div>
                  <div>
                    <label className="label" htmlFor="proj-notes">Implementation notes</label>
                    <textarea
                      id="proj-notes"
                      rows={5}
                      className="input resize-y"
                      maxLength={4000}
                      placeholder="Describe what you built, which requirements are done, how you tested it and what you learned. The evaluator checks functional requirements against your notes and completed milestones."
                      value={submitForm.notes}
                      onChange={(e) => setSubmitForm((f) => ({ ...f, notes: e.target.value }))}
                    />
                    <p className="mt-1 text-[11px] text-slate-400">Links are stored as submitted. SkillBridge evaluates milestone progress, artifacts, requirement keywords in your notes and documentation quality — it does not clone or inspect the repository.</p>
                  </div>
                  <button type="submit" className="btn-primary w-full" disabled={submitting}>
                    {submitting ? <RefreshCw className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}
                    {submitting ? 'Evaluating…' : 'Submit & evaluate'}
                  </button>
                </form>
              </section>
            )}

            {/* Evaluation result */}
            {evaluation && (
              <section className="card border-brand-200 p-6 dark:border-brand-500/30">
                <div className="flex items-center justify-between gap-3">
                  <h2 className="section-title">Evaluation</h2>
                  {evaluation.demo && <DemoBadge>Demo evaluation</DemoBadge>}
                </div>
                <div className="mt-4 flex items-center gap-4">
                  <ScoreRing value={evaluation.score ?? 0} size={96} stroke={9} />
                  <div className="min-w-0 flex-1">
                    <p className="text-sm font-semibold text-slate-800 dark:text-slate-100">Project score</p>
                    <p className="mt-0.5 text-xs leading-relaxed text-slate-500 dark:text-slate-400">
                      {evaluation.aiGenerated ? 'Narrative written by the configured AI provider.' : 'Narrative and score produced by the deterministic evaluation engine.'}
                    </p>
                  </div>
                </div>
                {evaluation.notice && (
                  <p className="mt-3 rounded-lg bg-amber-50 px-3 py-2 text-[11px] leading-relaxed text-amber-800 dark:bg-amber-500/10 dark:text-amber-300">{evaluation.notice}</p>
                )}
                {evaluation.feedback && (
                  <div className="mt-4">
                    <h3 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Feedback</h3>
                    <div className="mt-1.5"><RichText text={evaluation.feedback} className="text-slate-600 dark:text-slate-400" /></div>
                  </div>
                )}
                {(evaluation.actionItems || []).length > 0 && (
                  <div className="mt-4">
                    <h3 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Action items</h3>
                    <ul className="mt-2 space-y-1.5 text-sm text-slate-700 dark:text-slate-300">
                      {evaluation.actionItems.map((a, i) => <li key={i} className="flex gap-2"><ArrowRight className="mt-1 h-3.5 w-3.5 shrink-0 text-brand-500" />{a}</li>)}
                    </ul>
                  </div>
                )}
                {(evaluation.coverage || []).length > 0 && (
                  <div className="mt-4">
                    <h3 className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-500">Requirement coverage</h3>
                    <CoverageList coverage={evaluation.coverage} />
                  </div>
                )}
              </section>
            )}
          </div>
        </div>
      </div>
    );
  }

  // ------------------------------------------------------------------ list view
  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        icon={Briefcase}
        title="Real-World Project Engine"
        subtitle="Core innovation 3 — generate industry-style project blueprints tailored to your gaps, track milestones, submit your work and receive an honest evaluation."
        actions={
          <button type="button" className="btn-primary" onClick={() => { setShowGenerate((v) => !v); setError(''); }}>
            <Plus className="h-4 w-4" /> Generate project
          </button>
        }
      />

      {error && <Alert tone="error">{error}</Alert>}

      {showGenerate && (
        <form onSubmit={generate} className="card space-y-4 p-6">
          <div className="flex items-start justify-between gap-3">
            <div>
              <h2 className="section-title flex items-center gap-2"><Sparkles className="h-4 w-4 text-brand-500" /> Generate a project blueprint</h2>
              <p className="muted mt-1">
                {aiLive
                  ? 'The configured AI provider tailors a project to your profile and evidence gaps.'
                  : 'No live AI provider is configured: a curated blueprint is selected and adapted to your profile, clearly labelled as demo (aiGenerated=false).'}
              </p>
            </div>
            <button type="button" className="btn-ghost !px-2 !py-1.5" onClick={() => setShowGenerate(false)} aria-label="Close generate form"><X className="h-4 w-4" /></button>
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="label" htmlFor="gen-category">Category</label>
              <select id="gen-category" className="input" value={genForm.category} onChange={(e) => setGenForm((f) => ({ ...f, category: e.target.value }))}>
                <option value="">Auto — pick from my skill gaps</option>
                {PROJECT_CATEGORIES.map((c) => <option key={c} value={c}>{CATEGORY_LABELS[c]}</option>)}
              </select>
            </div>
            <div>
              <label className="label" htmlFor="gen-difficulty">Difficulty</label>
              <select id="gen-difficulty" className="input" value={genForm.difficulty} onChange={(e) => setGenForm((f) => ({ ...f, difficulty: e.target.value }))}>
                <option value="">Auto</option>
                <option value="EASY">Easy</option>
                <option value="MEDIUM">Medium</option>
                <option value="HARD">Hard</option>
              </select>
            </div>
            <div>
              <label className="label" htmlFor="gen-interest">Career interest (optional)</label>
              <input id="gen-interest" className="input" maxLength={300} placeholder="e.g. Java Full Stack Developer" value={genForm.careerInterest} onChange={(e) => setGenForm((f) => ({ ...f, careerInterest: e.target.value }))} />
            </div>
            <div>
              <label className="label" htmlFor="gen-tech">Preferred technologies (optional, comma separated)</label>
              <input id="gen-tech" className="input" placeholder="e.g. Spring Boot, MySQL, React" value={genForm.preferredTechnologies} onChange={(e) => setGenForm((f) => ({ ...f, preferredTechnologies: e.target.value }))} />
            </div>
            <div className="sm:col-span-2">
              <label className="label" htmlFor="gen-idea">Custom idea (optional)</label>
              <textarea id="gen-idea" rows={3} maxLength={600} className="input resize-y" placeholder="Describe your own project idea and SkillBridge will shape it into a structured blueprint." value={genForm.customIdea} onChange={(e) => setGenForm((f) => ({ ...f, customIdea: e.target.value }))} />
            </div>
          </div>
          <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
            <button type="button" className="btn-secondary" onClick={() => setShowGenerate(false)}>Cancel</button>
            <button type="submit" className="btn-primary" disabled={generating}>
              {generating ? <RefreshCw className="h-4 w-4 animate-spin" /> : <Sparkles className="h-4 w-4" />} {generating ? 'Generating…' : 'Generate blueprint'}
            </button>
          </div>
        </form>
      )}

      <div className="flex flex-wrap items-center gap-2 border-b border-slate-200 dark:border-slate-800">
        {[
          { value: 'mine', label: 'My projects', count: mine.length },
          { value: 'templates', label: 'Project library', count: templates.length },
        ].map((t) => (
          <button
            key={t.value}
            type="button"
            onClick={() => setTab(t.value)}
            className={`-mb-px flex items-center gap-2 border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
              tab === t.value ? 'border-brand-600 text-brand-700 dark:text-brand-300' : 'border-transparent text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
            }`}
          >
            {t.label}
            <span className="rounded-full bg-slate-100 px-1.5 py-0.5 text-[11px] font-semibold text-slate-600 dark:bg-slate-800 dark:text-slate-300">{t.count}</span>
          </button>
        ))}
      </div>

      {loading ? (
        <PageLoader label="Loading projects…" />
      ) : activeList.length === 0 ? (
        tab === 'mine' ? (
          <EmptyState
            icon={Briefcase}
            title="No projects generated yet"
            description="Generate a project tailored to your skill gaps. You will get a full blueprint: problem statement, requirements, database schema, API endpoints, milestones and evaluation criteria."
            action={<button type="button" className="btn-primary" onClick={() => setShowGenerate(true)}><Sparkles className="h-4 w-4" /> Generate my first project</button>}
          />
        ) : (
          <EmptyState icon={BookOpen} title="No templates available" description="The curated project library is empty. An administrator needs to seed the catalogue." />
        )
      ) : (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {activeList.map((p) => (
            <button
              key={p.id}
              type="button"
              onClick={() => openProject(p.id, { fromTemplate: tab === 'templates' })}
              className="card group flex flex-col p-5 text-left transition hover:-translate-y-0.5 hover:border-brand-300 hover:shadow-glow dark:hover:border-brand-500/40"
            >
              <div className="flex flex-wrap items-center gap-1.5">
                <Badge tone={p.difficulty}>{titleCase(p.difficulty)}</Badge>
                <Badge>{CATEGORY_LABELS[p.category] || titleCase(p.category)}</Badge>
                {!p.template && <StatusChip status={p.status} />}
                {p.demo && <DemoBadge>Demo</DemoBadge>}
              </div>
              <h3 className="mt-3 text-base font-semibold leading-snug text-slate-900 transition group-hover:text-brand-700 dark:text-white dark:group-hover:text-brand-300">{p.title}</h3>
              <div className="mt-3 flex items-center gap-2 text-xs text-slate-500 dark:text-slate-400">
                <ListChecks className="h-3.5 w-3.5" /> {p.completedMilestones}/{p.milestoneCount} milestones
                <span className="ml-auto flex items-center gap-1 text-slate-400 group-hover:text-brand-500">Open <ArrowRight className="h-3.5 w-3.5 transition group-hover:translate-x-0.5" /></span>
              </div>
              {!p.template && (
                <div className="mt-3"><ProgressBar value={p.progressPercent} showLabel /></div>
              )}
              {p.template && (
                <p className="mt-3 text-xs leading-relaxed text-slate-500 dark:text-slate-400">Curated library blueprint — preview requirements and milestones, then generate your own tracked copy.</p>
              )}
            </button>
          ))}
        </div>
      )}

      <Alert tone="warning" title="How evaluation stays honest">
        Submissions are scored from milestone progress (45%), artifacts such as repository/docs/deployment links (15%), functional-requirement keyword coverage in your
        notes (20%) and documentation quality (20%). SkillBridge <strong>does not fetch or inspect your GitHub repository</strong>, and any narrative is labelled as
        demo unless a live AI provider is configured.
      </Alert>
    </div>
  );
}
