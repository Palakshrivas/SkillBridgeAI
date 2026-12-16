/** Small formatting + presentation helpers shared across pages. */

export function formatDate(value, options = {}) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '—';
  return date.toLocaleDateString(undefined, {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    ...options,
  });
}

export function formatDateTime(value) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '—';
  return date.toLocaleString(undefined, {
    day: 'numeric',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function relativeTime(value) {
  if (!value) return '—';
  const date = new Date(value);
  const diff = Date.now() - date.getTime();
  const minutes = Math.round(diff / 60000);
  if (minutes < 1) return 'just now';
  if (minutes < 60) return `${minutes}m ago`;
  const hours = Math.round(minutes / 60);
  if (hours < 24) return `${hours}h ago`;
  const days = Math.round(hours / 24);
  if (days < 30) return `${days}d ago`;
  return formatDate(value);
}

export function titleCase(value) {
  if (!value) return '';
  return String(value)
    .toLowerCase()
    .split(/[_\s-]+/)
    .map((w) => w.charAt(0).toUpperCase() + w.slice(1))
    .join(' ');
}

export function scoreColor(score) {
  if (score === null || score === undefined) return 'text-slate-400';
  if (score >= 70) return 'text-emerald-600 dark:text-emerald-400';
  if (score >= 50) return 'text-amber-600 dark:text-amber-400';
  return 'text-rose-600 dark:text-rose-400';
}

export function scoreBarColor(score) {
  if (score >= 70) return 'bg-emerald-500';
  if (score >= 50) return 'bg-amber-500';
  return 'bg-rose-500';
}

export const STATUS_STYLES = {
  STRONG: 'bg-emerald-50 text-emerald-700 ring-1 ring-inset ring-emerald-600/20 dark:bg-emerald-500/10 dark:text-emerald-300',
  PROFICIENT: 'bg-sky-50 text-sky-700 ring-1 ring-inset ring-sky-600/20 dark:bg-sky-500/10 dark:text-sky-300',
  DEVELOPING: 'bg-amber-50 text-amber-700 ring-1 ring-inset ring-amber-600/20 dark:bg-amber-500/10 dark:text-amber-300',
  GAP: 'bg-rose-50 text-rose-700 ring-1 ring-inset ring-rose-600/20 dark:bg-rose-500/10 dark:text-rose-300',
  WEAK: 'bg-orange-50 text-orange-700 ring-1 ring-inset ring-orange-600/20 dark:bg-orange-500/10 dark:text-orange-300',
  NOT_ASSESSED: 'bg-slate-100 text-slate-600 ring-1 ring-inset ring-slate-500/20 dark:bg-slate-800 dark:text-slate-300',

  EASY: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300',
  MEDIUM: 'bg-amber-50 text-amber-700 dark:bg-amber-500/10 dark:text-amber-300',
  HARD: 'bg-rose-50 text-rose-700 dark:bg-rose-500/10 dark:text-rose-300',

  COMPLETED: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300',
  EVALUATED: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300',
  ACCEPTED: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300',
  PASSED: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300',
  IN_PROGRESS: 'bg-sky-50 text-sky-700 dark:bg-sky-500/10 dark:text-sky-300',
  GENERATED: 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300',
  PENDING: 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300',
  SUBMITTED: 'bg-indigo-50 text-indigo-700 dark:bg-indigo-500/10 dark:text-indigo-300',
  SKIPPED: 'bg-slate-100 text-slate-500 dark:bg-slate-800 dark:text-slate-400',
  ANALYZED: 'bg-indigo-50 text-indigo-700 dark:bg-indigo-500/10 dark:text-indigo-300',
  DEMO_NOT_EXECUTED: 'bg-amber-50 text-amber-800 dark:bg-amber-500/10 dark:text-amber-300',
  WRONG_ANSWER: 'bg-rose-50 text-rose-700 dark:bg-rose-500/10 dark:text-rose-300',
  COMPILE_ERROR: 'bg-rose-50 text-rose-700 dark:bg-rose-500/10 dark:text-rose-300',
  RUNTIME_ERROR: 'bg-rose-50 text-rose-700 dark:bg-rose-500/10 dark:text-rose-300',
  TIME_LIMIT_EXCEEDED: 'bg-rose-50 text-rose-700 dark:bg-rose-500/10 dark:text-rose-300',
  NOT_RUN: 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300',

  HIGH: 'bg-rose-50 text-rose-700 dark:bg-rose-500/10 dark:text-rose-300',
  LOW: 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300',
};

export function statusClass(status) {
  if (!status) return STATUS_STYLES.NOT_ASSESSED;
  return STATUS_STYLES[String(status).toUpperCase()] || 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300';
}

export function skillStatusLabel(status) {
  switch (status) {
    case 'STRONG':
      return 'Strong';
    case 'PROFICIENT':
      return 'Proficient';
    case 'DEVELOPING':
      return 'Developing';
    case 'GAP':
      return 'Theory–practice gap';
    case 'WEAK':
      return 'Weak';
    default:
      return 'Not assessed';
  }
}

export function readinessLevelStyle(level) {
  switch (level) {
    case 'Industry Ready':
      return 'bg-emerald-50 text-emerald-700 ring-emerald-600/20 dark:bg-emerald-500/10 dark:text-emerald-300';
    case 'Job Ready':
      return 'bg-teal-50 text-teal-700 ring-teal-600/20 dark:bg-teal-500/10 dark:text-teal-300';
    case 'Developing':
      return 'bg-amber-50 text-amber-700 ring-amber-600/20 dark:bg-amber-500/10 dark:text-amber-300';
    case 'Emerging':
      return 'bg-orange-50 text-orange-700 ring-orange-600/20 dark:bg-orange-500/10 dark:text-orange-300';
    case 'Beginner':
      return 'bg-rose-50 text-rose-700 ring-rose-600/20 dark:bg-rose-500/10 dark:text-rose-300';
    default:
      return 'bg-slate-100 text-slate-600 ring-slate-500/20 dark:bg-slate-800 dark:text-slate-300';
  }
}

export const CATEGORY_LABELS = {
  JAVA: 'Java',
  SPRING_BOOT: 'Spring Boot',
  FULL_STACK: 'Full Stack',
  REACT: 'React',
  DATABASE: 'Database / SQL',
  REST_API: 'REST API',
  AI_INTEGRATED: 'AI-Integrated App',
};

export const PROJECT_CATEGORIES = ['JAVA', 'SPRING_BOOT', 'FULL_STACK', 'REACT', 'DATABASE', 'REST_API', 'AI_INTEGRATED'];

export const SIMULATION_LABELS = {
  GIT: 'Git & PR Workflow',
  DEBUGGING: 'Production Debugging',
  TESTING: 'Testing',
  CODE_REVIEW: 'Code Review',
  API: 'REST API Design',
  AGILE: 'Agile Delivery',
};

export const MENTOR_MODES = [
  { value: 'EXPLAIN', label: 'Explain a concept', hint: 'Get a clear explanation of a topic with examples.' },
  { value: 'DEBUG', label: 'Debug my code', hint: 'Paste code and describe the bug — get guided debugging questions.' },
  { value: 'HINTS', label: 'Progressive hints', hint: 'Stuck on a problem? Get hints without being handed the full solution.' },
  { value: 'IMPROVE', label: 'Improve my code', hint: 'Get suggestions on readability, structure and edge cases.' },
  { value: 'CHAT', label: 'General chat', hint: 'Ask about career paths, interviews, learning strategy or anything technical.' },
];
