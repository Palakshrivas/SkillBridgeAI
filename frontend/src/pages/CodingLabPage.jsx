import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  ArrowLeft,
  CheckCircle2,
  ChevronRight,
  Clock,
  Code2,
  Eye,
  EyeOff,
  FileCode2,
  History,
  Lightbulb,
  Play,
  RotateCcw,
  Search,
  Send,
  Terminal,
  XCircle,
} from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { usePlatform } from '../context/PlatformContext.jsx';
import CodeEditor, { CodeBlock } from '../components/CodeEditor.jsx';
import { Alert, Badge, DemoBadge, EmptyState, PageHeader, PageLoader, StatusChip } from '../components/ui.jsx';
import { formatDateTime, relativeTime, titleCase } from '../lib/format.js';

const LANGUAGE_OPTIONS = [
  { value: 'java', label: 'Java', judge0: 'Java 17' },
  { value: 'python', label: 'Python', judge0: 'Python 3' },
  { value: 'cpp', label: 'C++', judge0: 'C++ 17' },
  { value: 'javascript', label: 'JavaScript', judge0: 'Node.js' },
];

const FALLBACK_STARTER = `// Write your solution here\n`;

function difficultyTone(d) {
  return String(d || '').toUpperCase();
}

export default function CodingLabPage() {
  const { judge0Configured } = usePlatform();
  const [tab, setTab] = useState('challenges');
  const [challenges, setChallenges] = useState([]);
  const [submissions, setSubmissions] = useState([]);
  const [listLoading, setListLoading] = useState(true);
  const [error, setError] = useState('');

  // filters
  const [query, setQuery] = useState('');
  const [difficulty, setDifficulty] = useState('ALL');
  const [category, setCategory] = useState('ALL');

  // workspace
  const [selectedId, setSelectedId] = useState(null);
  const [detail, setDetail] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [language, setLanguage] = useState('java');
  const [code, setCode] = useState('');
  const [customInput, setCustomInput] = useState('');
  const [running, setRunning] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [runResult, setRunResult] = useState(null);
  const [submitResult, setSubmitResult] = useState(null);
  const [workspaceError, setWorkspaceError] = useState('');
  const [showHint, setShowHint] = useState(false);
  const [showCustomInput, setShowCustomInput] = useState(false);
  const [outputTab, setOutputTab] = useState('testcases');
  const [historyDetail, setHistoryDetail] = useState(null);

  const loadList = useCallback(async () => {
    setListLoading(true);
    setError('');
    try {
      const [c, s] = await Promise.all([api.get('/challenges'), api.get('/submissions')]);
      setChallenges(c.data || []);
      setSubmissions(s.data || []);
    } catch (err) {
      setError(errorMessage(err, 'Unable to load coding challenges.'));
    } finally {
      setListLoading(false);
    }
  }, []);

  useEffect(() => {
    loadList();
  }, [loadList]);

  const openChallenge = useCallback(async (id) => {
    setSelectedId(id);
    setDetail(null);
    setDetailLoading(true);
    setWorkspaceError('');
    setRunResult(null);
    setSubmitResult(null);
    setShowHint(false);
    setOutputTab('testcases');
    try {
      const { data } = await api.get(`/challenges/${id}`);
      setDetail(data);
      const lang = (data.summary?.primaryLanguage || 'java').toLowerCase();
      setLanguage(LANGUAGE_OPTIONS.some((l) => l.value === lang) ? lang : 'java');
      setCode(data.starterCode || FALLBACK_STARTER);
      setCustomInput((data.sampleTestCases || [])[0]?.input || '');
    } catch (err) {
      setWorkspaceError(errorMessage(err, 'Unable to open the challenge.'));
    } finally {
      setDetailLoading(false);
    }
  }, []);

  const closeChallenge = () => {
    setSelectedId(null);
    setDetail(null);
    setRunResult(null);
    setSubmitResult(null);
  };

  const changeLanguage = (next) => {
    setLanguage(next);
    // Only replace the editor contents when it still holds the untouched starter code.
    if (!code || code === detail?.starterCode || code === FALLBACK_STARTER) {
      setCode(detail?.starterCode || FALLBACK_STARTER);
    }
  };

  const resetCode = () => {
    setCode(detail?.starterCode || FALLBACK_STARTER);
    setRunResult(null);
  };

  const run = async () => {
    if (!code.trim()) {
      setWorkspaceError('Write some code before running.');
      return;
    }
    setRunning(true);
    setWorkspaceError('');
    setRunResult(null);
    setOutputTab('run');
    try {
      const { data } = await api.post(`/challenges/${detail.summary.id}/run`, { language, code, customInput });
      setRunResult(data);
    } catch (err) {
      setWorkspaceError(errorMessage(err, 'Unable to run the code.'));
    } finally {
      setRunning(false);
    }
  };

  const submit = async () => {
    if (!code.trim()) {
      setWorkspaceError('Write some code before submitting.');
      return;
    }
    setSubmitting(true);
    setWorkspaceError('');
    setSubmitResult(null);
    try {
      const { data } = await api.post(`/challenges/${detail.summary.id}/submit`, { language, code, customInput: '' });
      setSubmitResult(data);
      setOutputTab('result');
      await loadList();
    } catch (err) {
      setWorkspaceError(errorMessage(err, 'Unable to submit the solution.'));
    } finally {
      setSubmitting(false);
    }
  };

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return challenges.filter((c) => {
      if (difficulty !== 'ALL' && c.difficulty !== difficulty) return false;
      if (category !== 'ALL' && c.category !== category) return false;
      if (q && !c.title.toLowerCase().includes(q) && !(c.skill || '').toLowerCase().includes(q) && !(c.category || '').toLowerCase().includes(q)) return false;
      return true;
    });
  }, [challenges, query, difficulty, category]);

  const categories = useMemo(() => [...new Set(challenges.map((c) => c.category).filter(Boolean))].sort(), [challenges]);
  const solvedCount = challenges.filter((c) => c.solved).length;

  // ------------------------------------------------------------------ workspace view
  if (selectedId) {
    if (detailLoading && !detail) return <PageLoader label="Loading challenge workspace…" />;
    if (!detail) {
      return (
        <div className="space-y-4">
          <Alert tone="error">{workspaceError || 'Challenge not found.'}</Alert>
          <button className="btn-secondary" onClick={closeChallenge}><ArrowLeft className="h-4 w-4" /> Back to challenges</button>
        </div>
      );
    }
    const s = detail.summary;
    const sampleTests = detail.sampleTestCases || [];
    const result = submitResult;
    const runOut = runResult;

    return (
      <div className="space-y-5 animate-fade-in">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <button type="button" className="btn-secondary !py-2 text-xs" onClick={closeChallenge}>
            <ArrowLeft className="h-4 w-4" /> All challenges
          </button>
          <div className="flex flex-wrap items-center gap-2">
            <Badge tone={difficultyTone(s.difficulty)}>{titleCase(s.difficulty)}</Badge>
            <Badge>{s.points} pts</Badge>
            <Badge>{s.skill}</Badge>
            {s.solved && <Badge tone="ACCEPTED"><CheckCircle2 className="h-3 w-3" /> Solved</Badge>}
          </div>
        </div>

        <PageHeader
          icon={Code2}
          title={s.title}
          subtitle={`${s.category} · ${s.attempts} previous ${s.attempts === 1 ? 'attempt' : 'attempts'} · Language of your choice below`}
        />

        {!judge0Configured && (
          <Alert tone="warning" title="Static inspection only — code is NOT executed in this environment">
            Judge0 is not configured. Run and Submit will save your code and return static feedback marked <strong>DEMO_NOT_EXECUTED</strong>; no test
            cases are run and <strong>no skill evidence is recorded</strong>. Configure <code className="font-mono">JUDGE0_BASE_URL</code> on the backend to
            enable real sandboxed execution.
          </Alert>
        )}

        <div className="grid gap-5 xl:grid-cols-12">
          {/* Left: problem statement */}
          <section className="card p-6 xl:col-span-5">
            <h2 className="section-title">Problem statement</h2>
            <p className="mt-3 whitespace-pre-wrap text-sm leading-relaxed text-slate-700 dark:text-slate-300">{detail.description}</p>

            <div className="mt-5 grid gap-4 sm:grid-cols-2">
              {detail.inputFormat && (
                <div>
                  <h3 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Input format</h3>
                  <p className="mt-1 whitespace-pre-wrap text-sm text-slate-600 dark:text-slate-400">{detail.inputFormat}</p>
                </div>
              )}
              {detail.outputFormat && (
                <div>
                  <h3 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Output format</h3>
                  <p className="mt-1 whitespace-pre-wrap text-sm text-slate-600 dark:text-slate-400">{detail.outputFormat}</p>
                </div>
              )}
            </div>

            <h3 className="mt-6 flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-slate-500">
              Sample test cases <span className="font-normal normal-case text-slate-400">({sampleTests.length} visible · {detail.hiddenTestCount} hidden · {detail.totalTestCases} total)</span>
            </h3>
            <div className="mt-3 space-y-3">
              {sampleTests.map((t) => (
                <div key={t.orderIndex} className="card-muted overflow-hidden">
                  <div className="grid grid-cols-2 divide-x divide-slate-200 dark:divide-slate-700">
                    <div className="p-3">
                      <p className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-400">Input</p>
                      <pre className="whitespace-pre-wrap break-words font-mono text-xs text-slate-700 dark:text-slate-300">{t.input || '(empty)'}</pre>
                    </div>
                    <div className="p-3">
                      <p className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-400">Expected output</p>
                      <pre className="whitespace-pre-wrap break-words font-mono text-xs text-slate-700 dark:text-slate-300">{t.expectedOutput}</pre>
                    </div>
                  </div>
                  {t.explanation && <p className="border-t border-slate-200 px-3 py-2 text-xs text-slate-500 dark:border-slate-700 dark:text-slate-400">{t.explanation}</p>}
                </div>
              ))}
            </div>

            {detail.solutionHint && (
              <div className="mt-5">
                <button type="button" className="btn-secondary !py-2 text-xs" onClick={() => setShowHint((v) => !v)}>
                  {showHint ? <EyeOff className="h-3.5 w-3.5" /> : <Lightbulb className="h-3.5 w-3.5" />} {showHint ? 'Hide hint' : 'Show solution hint'}
                </button>
                {showHint && (
                  <p className="mt-2.5 rounded-xl border border-amber-200 bg-amber-50 px-3.5 py-3 text-sm leading-relaxed text-amber-900 dark:border-amber-500/30 dark:bg-amber-500/10 dark:text-amber-100">
                    {detail.solutionHint}
                  </p>
                )}
              </div>
            )}
          </section>

          {/* Right: editor + output */}
          <section className="space-y-5 xl:col-span-7">
            <div className="card overflow-hidden">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 px-4 py-3 dark:border-slate-800">
                <div className="flex items-center gap-2">
                  <FileCode2 className="h-4 w-4 text-brand-500" />
                  <select
                    className="input !w-auto !py-1.5 text-xs font-semibold"
                    value={language}
                    onChange={(e) => changeLanguage(e.target.value)}
                    aria-label="Programming language"
                  >
                    {LANGUAGE_OPTIONS.map((l) => (
                      <option key={l.value} value={l.value}>{l.label} · {l.judge0}</option>
                    ))}
                  </select>
                  <button type="button" className="btn-ghost !px-2.5 !py-1.5 text-xs" onClick={resetCode} title="Reset to starter code">
                    <RotateCcw className="h-3.5 w-3.5" /> Reset
                  </button>
                </div>
                <div className="flex items-center gap-2">
                  <button type="button" className="btn-secondary !px-3.5 !py-2 text-xs" onClick={run} disabled={running || submitting}>
                    <Play className="h-3.5 w-3.5" /> {running ? 'Running…' : 'Run'}
                  </button>
                  <button type="button" className="btn-primary !px-3.5 !py-2 text-xs" onClick={submit} disabled={submitting || running}>
                    <Send className="h-3.5 w-3.5" /> {submitting ? 'Submitting…' : 'Submit'}
                  </button>
                </div>
              </div>
              <div className="p-3">
                <CodeEditor value={code} onChange={setCode} language={language} minHeight={320} maxHeight={520} ariaLabel="Solution code editor" />
              </div>
              <div className="border-t border-slate-200 px-4 py-3 dark:border-slate-800">
                <button type="button" className="flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-slate-700 dark:text-slate-400 dark:hover:text-slate-200" onClick={() => setShowCustomInput((v) => !v)}>
                  <ChevronRight className={`h-3.5 w-3.5 transition ${showCustomInput ? 'rotate-90' : ''}`} /> Custom input (for Run)
                </button>
                {showCustomInput && (
                  <textarea
                    rows={3}
                    className="input mt-2 font-mono text-xs"
                    placeholder="Input passed to stdin when you press Run"
                    value={customInput}
                    onChange={(e) => setCustomInput(e.target.value)}
                    aria-label="Custom input"
                  />
                )}
              </div>
            </div>

            {workspaceError && <Alert tone="error">{workspaceError}</Alert>}

            {/* Output panel */}
            <div className="card overflow-hidden">
              <div className="flex items-center gap-1 border-b border-slate-200 px-3 pt-3 dark:border-slate-800">
                {[
                  { value: 'testcases', label: 'Test cases', icon: CheckCircle2 },
                  { value: 'run', label: 'Run output', icon: Terminal },
                  { value: 'result', label: 'Submission result', icon: History },
                ].map((t) => (
                  <button
                    key={t.value}
                    type="button"
                    onClick={() => setOutputTab(t.value)}
                    className={`flex items-center gap-1.5 rounded-t-lg px-3.5 py-2 text-xs font-semibold transition ${
                      outputTab === t.value
                        ? 'border-b-2 border-brand-500 text-brand-700 dark:text-brand-300'
                        : 'text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
                    }`}
                  >
                    <t.icon className="h-3.5 w-3.5" /> {t.label}
                  </button>
                ))}
              </div>

              <div className="p-4">
                {outputTab === 'testcases' && (
                  <div className="space-y-2.5">
                    <p className="text-xs text-slate-500 dark:text-slate-400">
                      Submit your solution to be checked against all {detail.totalTestCases} test cases (including {detail.hiddenTestCount} hidden). Hidden inputs and expected outputs are never shown.
                    </p>
                  </div>
                )}

                {outputTab === 'run' && (
                  <>
                    {!runOut ? (
                      <p className="text-sm text-slate-500 dark:text-slate-400">Press <strong>Run</strong> to execute your code with the custom input. Run does not grade your solution and adds no skill evidence.</p>
                    ) : (
                      <div className="space-y-3">
                        {runOut.demo ? (
                          <Alert tone="warning" title="Not executed — demo mode">
                            {runOut.message || 'Judge0 is not configured, so the code was only inspected statically.'}
                          </Alert>
                        ) : (
                          <div className="flex flex-wrap items-center gap-2">
                            <StatusChip status={runOut.status} />
                            <Badge>{runOut.statusLabel}</Badge>
                            {runOut.timeMs != null && <Badge><Clock className="h-3 w-3" /> {runOut.timeMs} ms</Badge>}
                            {runOut.memoryKb != null && <Badge>{Math.round(runOut.memoryKb / 1024 * 10) / 10} MB</Badge>}
                          </div>
                        )}
                        {runOut.stdout && (
                          <div>
                            <p className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-400">stdout</p>
                            <pre className="code-surface max-h-56 p-3 whitespace-pre-wrap break-words text-[12px]">{runOut.stdout}</pre>
                          </div>
                        )}
                        {runOut.stderr && (
                          <div>
                            <p className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-400">stderr</p>
                            <pre className="code-surface max-h-56 border-rose-500/40 p-3 whitespace-pre-wrap break-words text-[12px] text-rose-200">{runOut.stderr}</pre>
                          </div>
                        )}
                        {runOut.compileOutput && (
                          <div>
                            <p className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-400">compiler output</p>
                            <pre className="code-surface max-h-56 p-3 whitespace-pre-wrap break-words text-[12px] text-amber-200">{runOut.compileOutput}</pre>
                          </div>
                        )}
                        {runOut.message && !runOut.demo && !runOut.stdout && !runOut.stderr && !runOut.compileOutput && (
                          <p className="text-sm text-slate-500 dark:text-slate-400">{runOut.message}</p>
                        )}
                      </div>
                    )}
                  </>
                )}

                {outputTab === 'result' && (
                  <>
                    {!result ? (
                      <p className="text-sm text-slate-500 dark:text-slate-400">No submission yet for this session. Press <strong>Submit</strong> to grade your code against every test case and record evidence for <strong>{s.skill}</strong> if accepted.</p>
                    ) : (
                      <div className="space-y-4">
                        {result.demo || result.submission.status === 'DEMO_NOT_EXECUTED' ? (
                          <Alert tone="warning" title="Submission saved — NOT executed (demo mode)">
                            {result.message || 'Judge0 is not configured. This submission is stored with status DEMO_NOT_EXECUTED, was not run against test cases, and does not count towards solved challenges or skill evidence.'}
                          </Alert>
                        ) : (
                          <Alert tone={result.accepted ? 'success' : 'error'} title={result.accepted ? 'Accepted' : 'Not accepted'}>
                            {result.message}
                          </Alert>
                        )}
                        <div className="flex flex-wrap items-center gap-2">
                          <StatusChip status={result.submission.status} />
                          <Badge tone={difficultyTone(s.difficulty)}>{titleCase(s.difficulty)}</Badge>
                          <Badge>{result.submission.language}</Badge>
                          <Badge>{result.submission.passedTests}/{result.submission.totalTests} tests passed</Badge>
                          {result.submission.executionTimeMs != null && <Badge>{result.submission.executionTimeMs} ms</Badge>}
                          <span className="text-xs text-slate-400">{formatDateTime(result.submission.submittedAt)}</span>
                        </div>

                        {result.submission.failureMessage && (
                          <p className="text-sm text-slate-600 dark:text-slate-400">{result.submission.failureMessage}</p>
                        )}
                        {result.submission.compilerOutput && (
                          <div>
                            <p className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-400">Compiler output</p>
                            <pre className="code-surface max-h-48 p-3 whitespace-pre-wrap break-words text-[12px] text-amber-200">{result.submission.compilerOutput}</pre>
                          </div>
                        )}

                        {(result.tests || []).length > 0 && (
                          <div className="space-y-2">
                            <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Test results</p>
                            {result.tests.map((t) => (
                              <div key={t.orderIndex} className={`rounded-xl border px-3.5 py-2.5 text-xs ${t.passed ? 'border-emerald-200 bg-emerald-50/60 dark:border-emerald-500/30 dark:bg-emerald-500/10' : 'border-rose-200 bg-rose-50/60 dark:border-rose-500/30 dark:bg-rose-500/10'}`}>
                                <div className="flex flex-wrap items-center gap-2">
                                  {t.passed ? <CheckCircle2 className="h-4 w-4 text-emerald-600 dark:text-emerald-400" /> : <XCircle className="h-4 w-4 text-rose-600 dark:text-rose-400" />}
                                  <span className="font-semibold text-slate-800 dark:text-slate-100">Test {t.orderIndex + 1}{t.hidden ? ' (hidden)' : ''}</span>
                                  <StatusChip status={t.passed ? 'ACCEPTED' : 'WRONG_ANSWER'} />
                                  {t.timeMs != null && <span className="text-slate-500">{t.timeMs} ms</span>}
                                </div>
                                {!t.hidden && !t.passed && (
                                  <div className="mt-2 grid gap-2 sm:grid-cols-3">
                                    <div><p className="font-semibold text-slate-500">Input</p><pre className="mt-0.5 whitespace-pre-wrap break-words font-mono">{t.input || '(empty)'}</pre></div>
                                    <div><p className="font-semibold text-slate-500">Expected</p><pre className="mt-0.5 whitespace-pre-wrap break-words font-mono">{t.expectedOutput}</pre></div>
                                    <div><p className="font-semibold text-slate-500">Your output</p><pre className="mt-0.5 whitespace-pre-wrap break-words font-mono">{t.actualOutput || '(empty)'}</pre></div>
                                  </div>
                                )}
                                {t.stderr && <pre className="mt-2 whitespace-pre-wrap break-words font-mono text-rose-700 dark:text-rose-300">{t.stderr}</pre>}
                              </div>
                            ))}
                          </div>
                        )}
                      </div>
                    )}
                  </>
                )}
              </div>
            </div>
          </section>
        </div>
      </div>
    );
  }

  // ------------------------------------------------------------------ list view
  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        icon={Code2}
        title="Coding Lab"
        subtitle="Practice data structures, algorithms, SQL and more. Accepted submissions executed by Judge0 become practical evidence for your skill profile."
        badge={<Badge>{solvedCount}/{challenges.length} solved</Badge>}
      />

      {error && <Alert tone="error">{error}</Alert>}
      {!judge0Configured && (
        <Alert tone="warning" title="Demo execution mode — static analysis only">
          Judge0 is not configured on the backend, so code you run or submit is inspected statically and marked <strong>DEMO_NOT_EXECUTED</strong>. No test
          cases are executed and no skill evidence is recorded. Set <code className="font-mono">JUDGE0_BASE_URL</code> (and <code className="font-mono">JUDGE0_AUTH_TOKEN</code> if needed) to enable real execution.
        </Alert>
      )}

      <div className="flex flex-wrap items-center gap-2 border-b border-slate-200 dark:border-slate-800">
        {[
          { value: 'challenges', label: 'Challenges', icon: Code2, count: challenges.length },
          { value: 'submissions', label: 'My submissions', icon: History, count: submissions.length },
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
            <span className="rounded-full bg-slate-100 px-1.5 py-0.5 text-[11px] font-semibold text-slate-600 dark:bg-slate-800 dark:text-slate-300">{t.count}</span>
          </button>
        ))}
      </div>

      {tab === 'challenges' && (
        <>
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input className="input pl-9" placeholder="Search by title, skill or category…" value={query} onChange={(e) => setQuery(e.target.value)} aria-label="Search challenges" />
            </div>
            <select className="input sm:w-44" value={difficulty} onChange={(e) => setDifficulty(e.target.value)} aria-label="Filter by difficulty">
              <option value="ALL">All difficulties</option>
              <option value="EASY">Easy</option>
              <option value="MEDIUM">Medium</option>
              <option value="HARD">Hard</option>
            </select>
            <select className="input sm:w-52" value={category} onChange={(e) => setCategory(e.target.value)} aria-label="Filter by category">
              <option value="ALL">All categories</option>
              {categories.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </div>

          {listLoading ? (
            <PageLoader label="Loading challenges…" />
          ) : filtered.length === 0 ? (
            <EmptyState icon={Code2} title="No challenges match your filters" description="Try clearing the search or choosing another difficulty." />
          ) : (
            <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
              {filtered.map((c) => (
                <button
                  key={c.id}
                  type="button"
                  onClick={() => openChallenge(c.id)}
                  className="card group flex flex-col p-5 text-left transition hover:-translate-y-0.5 hover:border-brand-300 hover:shadow-glow dark:hover:border-brand-500/40"
                >
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex flex-wrap items-center gap-1.5">
                      <Badge tone={difficultyTone(c.difficulty)}>{titleCase(c.difficulty)}</Badge>
                      <Badge>{c.points} pts</Badge>
                    </div>
                    {c.solved ? (
                      <span className="chip bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300"><CheckCircle2 className="h-3.5 w-3.5" /> Solved</span>
                    ) : c.attempts > 0 ? (
                      <span className="chip bg-amber-50 text-amber-700 dark:bg-amber-500/10 dark:text-amber-300">Attempted</span>
                    ) : null}
                  </div>
                  <h3 className="mt-3 text-base font-semibold text-slate-900 transition group-hover:text-brand-700 dark:text-white dark:group-hover:text-brand-300">{c.title}</h3>
                  <p className="mt-1.5 text-xs text-slate-500 dark:text-slate-400">{c.category} · {c.skill}</p>
                  <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3 text-xs text-slate-500 dark:border-slate-800 dark:text-slate-400">
                    <span className="font-medium uppercase">{c.primaryLanguage}</span>
                    <span className="flex items-center gap-1 text-slate-400">{c.attempts} {c.attempts === 1 ? 'attempt' : 'attempts'} <ChevronRight className="h-3.5 w-3.5 transition group-hover:translate-x-0.5 group-hover:text-brand-500" /></span>
                  </div>
                </button>
              ))}
            </div>
          )}
        </>
      )}

      {tab === 'submissions' && (
        <section className="card overflow-hidden">
          {listLoading ? (
            <PageLoader label="Loading your submissions…" />
          ) : submissions.length === 0 ? (
            <div className="p-6">
              <EmptyState icon={History} title="No submissions yet" description="Open a challenge, write your solution and submit it. Your full submission history will appear here." action={<button className="btn-primary" onClick={() => setTab('challenges')}>Browse challenges</button>} />
            </div>
          ) : (
            <div className="overflow-x-auto thin-scroll">
              <table className="table-base">
                <thead>
                  <tr>
                    <th>Challenge</th>
                    <th>Language</th>
                    <th>Status</th>
                    <th>Tests</th>
                    <th>Time</th>
                    <th>Submitted</th>
                    <th />
                  </tr>
                </thead>
                <tbody>
                  {submissions.map((sub) => (
                    <tr key={sub.id}>
                      <td className="font-semibold text-slate-800 dark:text-slate-100">{sub.challengeTitle}<div className="text-[11px] font-normal text-slate-400">#{sub.id}</div></td>
                      <td className="text-xs uppercase text-slate-500">{sub.language}</td>
                      <td>
                        <div className="flex items-center gap-1.5">
                          <StatusChip status={sub.status} />
                          {sub.demo && <DemoBadge>Not executed</DemoBadge>}
                        </div>
                      </td>
                      <td className="tabular-nums text-xs">{sub.totalTests > 0 ? `${sub.passedTests}/${sub.totalTests}` : '—'}</td>
                      <td className="tabular-nums text-xs">{sub.executionTimeMs != null ? `${sub.executionTimeMs} ms` : '—'}</td>
                      <td className="whitespace-nowrap text-xs text-slate-500" title={formatDateTime(sub.submittedAt)}>{relativeTime(sub.submittedAt)}</td>
                      <td className="text-right">
                        <button type="button" className="btn-secondary !px-3 !py-1.5 text-xs" onClick={() => setHistoryDetail(sub)}>View code</button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}

      {historyDetail && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
          <div className="absolute inset-0 bg-slate-950/50 backdrop-blur-sm" onClick={() => setHistoryDetail(null)} aria-hidden="true" />
          <div className="relative z-10 flex max-h-[88vh] w-full max-w-3xl flex-col overflow-hidden rounded-2xl bg-white shadow-2xl dark:bg-slate-900" role="dialog" aria-modal="true">
            <div className="flex items-start justify-between gap-3 border-b border-slate-200 px-5 py-4 dark:border-slate-800">
              <div>
                <h2 className="text-base font-semibold text-slate-900 dark:text-white">{historyDetail.challengeTitle}</h2>
                <div className="mt-1.5 flex flex-wrap items-center gap-1.5">
                  <StatusChip status={historyDetail.status} />
                  <Badge>{historyDetail.language}</Badge>
                  {historyDetail.totalTests > 0 && <Badge>{historyDetail.passedTests}/{historyDetail.totalTests} tests</Badge>}
                  {historyDetail.demo && <DemoBadge>Not executed</DemoBadge>}
                  <span className="text-xs text-slate-400">{formatDateTime(historyDetail.submittedAt)}</span>
                </div>
              </div>
              <button type="button" className="btn-ghost !px-2 !py-1" onClick={() => setHistoryDetail(null)}>Close</button>
            </div>
            <div className="thin-scroll flex-1 space-y-4 overflow-y-auto p-5">
              {historyDetail.failureMessage && <Alert tone="warning">{historyDetail.failureMessage}</Alert>}
              <CodeBlock code={historyDetail.sourceCode} language={historyDetail.language} />
              {historyDetail.stdout && (
                <div><p className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-400">stdout</p><pre className="code-surface p-3 whitespace-pre-wrap text-xs">{historyDetail.stdout}</pre></div>
              )}
              {historyDetail.stderr && (
                <div><p className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-400">stderr</p><pre className="code-surface border-rose-500/40 p-3 whitespace-pre-wrap text-xs text-rose-200">{historyDetail.stderr}</pre></div>
              )}
              {historyDetail.compilerOutput && (
                <div><p className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-400">compiler output</p><pre className="code-surface p-3 whitespace-pre-wrap text-xs text-amber-200">{historyDetail.compilerOutput}</pre></div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
