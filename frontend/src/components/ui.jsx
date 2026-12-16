import { AlertTriangle, CheckCircle2, Info, Loader2, X } from 'lucide-react';
import { scoreBarColor, scoreColor, statusClass, titleCase } from '../lib/format.js';

export function Spinner({ className = 'h-5 w-5' }) {
  return <Loader2 className={`${className} animate-spin`} aria-hidden="true" />;
}

export function PageLoader({ label = 'Loading…' }) {
  return (
    <div className="flex min-h-[300px] flex-col items-center justify-center gap-3 text-slate-500 dark:text-slate-400">
      <Spinner className="h-7 w-7 text-brand-600" />
      <p className="text-sm">{label}</p>
    </div>
  );
}

export function PageHeader({ title, subtitle, icon: Icon, actions, badge }) {
  return (
    <div className="mb-6 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
      <div className="flex items-start gap-3.5">
        {Icon && (
          <div className="mt-0.5 flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl bg-gradient-to-br from-brand-500 to-violet-500 text-white shadow-glow">
            <Icon className="h-5 w-5" />
          </div>
        )}
        <div>
          <div className="flex flex-wrap items-center gap-2">
            <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">{title}</h1>
            {badge}
          </div>
          {subtitle && <p className="mt-1 max-w-3xl text-sm text-slate-500 dark:text-slate-400">{subtitle}</p>}
        </div>
      </div>
      {actions && <div className="flex shrink-0 flex-wrap items-center gap-2">{actions}</div>}
    </div>
  );
}

export function Badge({ children, tone, className = '' }) {
  const cls = tone ? statusClass(tone) : 'bg-brand-50 text-brand-700 dark:bg-brand-500/10 dark:text-brand-300';
  return <span className={`chip ${cls} ${className}`}>{children}</span>;
}

export function StatCard({ label, value, sub, icon: Icon, tone = 'brand', trend }) {
  const tones = {
    brand: 'bg-brand-50 text-brand-600 dark:bg-brand-500/15 dark:text-brand-300',
    emerald: 'bg-emerald-50 text-emerald-600 dark:bg-emerald-500/15 dark:text-emerald-300',
    amber: 'bg-amber-50 text-amber-600 dark:bg-amber-500/15 dark:text-amber-300',
    rose: 'bg-rose-50 text-rose-600 dark:bg-rose-500/15 dark:text-rose-300',
    violet: 'bg-violet-50 text-violet-600 dark:bg-violet-500/15 dark:text-violet-300',
    sky: 'bg-sky-50 text-sky-600 dark:bg-sky-500/15 dark:text-sky-300',
  };
  return (
    <div className="card p-5">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="truncate text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">{label}</p>
          <p className="mt-2 text-2xl font-bold tracking-tight text-slate-900 dark:text-white">{value}</p>
          {sub && <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">{sub}</p>}
        </div>
        {Icon && (
          <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${tones[tone] || tones.brand}`}>
            <Icon className="h-5 w-5" />
          </div>
        )}
      </div>
      {trend}
    </div>
  );
}

export function ProgressBar({ value = 0, colorClass, className = 'h-2', showLabel = false }) {
  const pct = Math.max(0, Math.min(100, Number(value) || 0));
  return (
    <div className={`flex items-center gap-2 ${showLabel ? 'w-full' : ''}`}>
      <div className={`${showLabel ? 'flex-1' : 'w-full'} overflow-hidden rounded-full bg-slate-100 dark:bg-slate-800 ${className}`}>
        <div
          className={`${className} rounded-full transition-all duration-700 ${colorClass || scoreBarColor(pct)}`}
          style={{ width: `${pct}%` }}
        />
      </div>
      {showLabel && <span className="w-10 shrink-0 text-right text-xs font-semibold tabular-nums text-slate-600 dark:text-slate-300">{Math.round(pct)}%</span>}
    </div>
  );
}

export function ScoreRing({ value = 0, size = 120, stroke = 10, label, sublabel, colorClass }) {
  const pct = Math.max(0, Math.min(100, Number(value) || 0));
  const radius = (size - stroke) / 2;
  const circumference = 2 * Math.PI * radius;
  const offset = circumference - (pct / 100) * circumference;
  let strokeColor = colorClass;
  if (!strokeColor) {
    if (pct >= 70) strokeColor = 'stroke-emerald-500';
    else if (pct >= 50) strokeColor = 'stroke-amber-500';
    else if (pct > 0) strokeColor = 'stroke-rose-500';
    else strokeColor = 'stroke-slate-300 dark:stroke-slate-700';
  }
  return (
    <div className="relative inline-flex items-center justify-center" style={{ width: size, height: size }}>
      <svg width={size} height={size} className="-rotate-90">
        <circle cx={size / 2} cy={size / 2} r={radius} strokeWidth={stroke} fill="none" className="stroke-slate-100 dark:stroke-slate-800" />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          strokeWidth={stroke}
          fill="none"
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={offset}
          className={`${strokeColor} transition-all duration-1000`}
        />
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center text-center">
        <span className="text-2xl font-bold tabular-nums text-slate-900 dark:text-white">{label ?? Math.round(pct)}</span>
        {sublabel && <span className="text-[11px] font-medium text-slate-500 dark:text-slate-400">{sublabel}</span>}
      </div>
    </div>
  );
}

export function EmptyState({ icon: Icon, title, description, action, className = '' }) {
  return (
    <div className={`flex flex-col items-center justify-center rounded-2xl border border-dashed border-slate-300 bg-slate-50/60 px-6 py-12 text-center dark:border-slate-700 dark:bg-slate-900/40 ${className}`}>
      {Icon && (
        <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-white text-slate-400 shadow-sm ring-1 ring-slate-200 dark:bg-slate-800 dark:ring-slate-700">
          <Icon className="h-6 w-6" />
        </div>
      )}
      <h3 className="text-base font-semibold text-slate-800 dark:text-slate-100">{title}</h3>
      {description && <p className="mt-1.5 max-w-md text-sm text-slate-500 dark:text-slate-400">{description}</p>}
      {action && <div className="mt-5">{action}</div>}
    </div>
  );
}

export function Alert({ tone = 'info', title, children, className = '' }) {
  const tones = {
    info: { wrap: 'border-sky-200 bg-sky-50 text-sky-900 dark:border-sky-500/30 dark:bg-sky-500/10 dark:text-sky-100', Icon: Info },
    success: { wrap: 'border-emerald-200 bg-emerald-50 text-emerald-900 dark:border-emerald-500/30 dark:bg-emerald-500/10 dark:text-emerald-100', Icon: CheckCircle2 },
    warning: { wrap: 'border-amber-200 bg-amber-50 text-amber-900 dark:border-amber-500/30 dark:bg-amber-500/10 dark:text-amber-100', Icon: AlertTriangle },
    error: { wrap: 'border-rose-200 bg-rose-50 text-rose-900 dark:border-rose-500/30 dark:bg-rose-500/10 dark:text-rose-100', Icon: AlertTriangle },
  };
  const { wrap, Icon } = tones[tone] || tones.info;
  return (
    <div className={`flex items-start gap-3 rounded-xl border px-4 py-3 text-sm ${wrap} ${className}`} role={tone === 'error' ? 'alert' : 'status'}>
      <Icon className="mt-0.5 h-4 w-4 shrink-0" />
      <div className="min-w-0 flex-1">
        {title && <p className="font-semibold">{title}</p>}
        {children && <div className={title ? 'mt-0.5 opacity-90' : ''}>{children}</div>}
      </div>
    </div>
  );
}

export function Modal({ open, onClose, title, children, footer, size = 'max-w-lg' }) {
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="absolute inset-0 bg-slate-950/50 backdrop-blur-sm" onClick={onClose} aria-hidden="true" />
      <div className={`relative z-10 w-full ${size} animate-fade-in rounded-2xl bg-white shadow-2xl dark:bg-slate-900`} role="dialog" aria-modal="true">
        <div className="flex items-center justify-between border-b border-slate-200 px-5 py-4 dark:border-slate-800">
          <h2 className="text-base font-semibold text-slate-900 dark:text-white">{title}</h2>
          <button type="button" onClick={onClose} className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-600 dark:hover:bg-slate-800" aria-label="Close">
            <X className="h-4 w-4" />
          </button>
        </div>
        <div className="max-h-[70vh] overflow-y-auto px-5 py-4 thin-scroll">{children}</div>
        {footer && <div className="flex justify-end gap-2 border-t border-slate-200 px-5 py-4 dark:border-slate-800">{footer}</div>}
      </div>
    </div>
  );
}

export function Tabs({ tabs, value, onChange }) {
  return (
    <div className="inline-flex flex-wrap gap-1 rounded-xl bg-slate-100 p-1 dark:bg-slate-800/70">
      {tabs.map((tab) => {
        const active = tab.value === value;
        return (
          <button
            key={tab.value}
            type="button"
            onClick={() => onChange(tab.value)}
            className={`rounded-lg px-3.5 py-1.5 text-sm font-medium transition ${
              active
                ? 'bg-white text-slate-900 shadow-sm dark:bg-slate-900 dark:text-white'
                : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-200'
            }`}
          >
            {tab.label}
            {tab.count !== undefined && (
              <span className={`ml-1.5 rounded-full px-1.5 py-0.5 text-[11px] font-semibold ${active ? 'bg-brand-50 text-brand-700 dark:bg-brand-500/15 dark:text-brand-300' : 'bg-slate-200 text-slate-600 dark:bg-slate-700 dark:text-slate-300'}`}>
                {tab.count}
              </span>
            )}
          </button>
        );
      })}
    </div>
  );
}

export function Toggle({ checked, onChange, label, description }) {
  return (
    <label className="flex cursor-pointer items-start justify-between gap-4">
      <span>
        <span className="block text-sm font-medium text-slate-800 dark:text-slate-200">{label}</span>
        {description && <span className="mt-0.5 block text-xs text-slate-500 dark:text-slate-400">{description}</span>}
      </span>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        onClick={() => onChange(!checked)}
        className={`relative mt-0.5 inline-flex h-6 w-11 shrink-0 items-center rounded-full transition ${checked ? 'bg-brand-600' : 'bg-slate-300 dark:bg-slate-700'}`}
      >
        <span className={`inline-block h-4 w-4 transform rounded-full bg-white shadow transition ${checked ? 'translate-x-6' : 'translate-x-1'}`} />
      </button>
    </label>
  );
}

export function DemoBadge({ children = 'Demo data' }) {
  return (
    <span className="chip bg-amber-100 text-amber-800 ring-1 ring-inset ring-amber-600/20 dark:bg-amber-500/15 dark:text-amber-300">
      <AlertTriangle className="h-3 w-3" /> {children}
    </span>
  );
}

/**
 * Renders assistant text safely as plain React nodes (no dangerouslySetInnerHTML).
 * Supports lightweight formatting: headings (#), bullets (- / *), numbered lists, fenced code blocks and **bold**.
 */
export function RichText({ text, className = '' }) {
  if (!text) return null;
  const blocks = [];
  const lines = String(text).split(/\r?\n/);
  let i = 0;
  let list = null;
  let listType = null;
  const flushList = () => {
    if (list) {
      blocks.push({ type: listType, items: list });
      list = null;
      listType = null;
    }
  };
  while (i < lines.length) {
    const line = lines[i];
    if (line.trim().startsWith('```')) {
      flushList();
      const code = [];
      i += 1;
      while (i < lines.length && !lines[i].trim().startsWith('```')) {
        code.push(lines[i]);
        i += 1;
      }
      blocks.push({ type: 'pre', text: code.join('\n') });
      i += 1;
      continue;
    }
    if (/^\s*[-*]\s+/.test(line)) {
      if (listType !== 'ul') flushList();
      listType = 'ul';
      list = list || [];
      list.push(line.replace(/^\s*[-*]\s+/, ''));
      i += 1;
      continue;
    }
    if (/^\s*\d+[.)]\s+/.test(line)) {
      if (listType !== 'ol') flushList();
      listType = 'ol';
      list = list || [];
      list.push(line.replace(/^\s*\d+[.)]\s+/, ''));
      i += 1;
      continue;
    }
    flushList();
    if (/^#{1,4}\s+/.test(line.trim())) {
      blocks.push({ type: 'h', text: line.trim().replace(/^#{1,4}\s+/, '') });
    } else if (line.trim() !== '') {
      blocks.push({ type: 'p', text: line });
    }
    i += 1;
  }
  flushList();

  const inline = (str) => {
    const parts = String(str).split(/(\*\*[^*]+\*\*|`[^`]+`)/g);
    return parts.map((part, idx) => {
      if (part.startsWith('**') && part.endsWith('**')) return <strong key={idx} className="font-semibold">{part.slice(2, -2)}</strong>;
      if (part.startsWith('`') && part.endsWith('`')) {
        return <code key={idx} className="rounded bg-slate-100 px-1 py-0.5 font-mono text-[12px] text-slate-800 dark:bg-slate-800 dark:text-slate-200">{part.slice(1, -1)}</code>;
      }
      return <span key={idx}>{part}</span>;
    });
  };

  return (
    <div className={`space-y-2.5 text-sm leading-relaxed ${className}`}>
      {blocks.map((b, idx) => {
        if (b.type === 'h') return <h4 key={idx} className="pt-1 text-sm font-semibold text-slate-900 dark:text-white">{inline(b.text)}</h4>;
        if (b.type === 'pre') {
          return (
            <pre key={idx} className="code-surface max-w-full p-3 text-[12px]">
              <code>{b.text}</code>
            </pre>
          );
        }
        if (b.type === 'ul') {
          return (
            <ul key={idx} className="list-disc space-y-1 pl-5">
              {b.items.map((item, j) => <li key={j}>{inline(item)}</li>)}
            </ul>
          );
        }
        if (b.type === 'ol') {
          return (
            <ol key={idx} className="list-decimal space-y-1 pl-5">
              {b.items.map((item, j) => <li key={j}>{inline(item)}</li>)}
            </ol>
          );
        }
        return <p key={idx}>{inline(b.text)}</p>;
      })}
    </div>
  );
}

export function KeyValue({ label, value }) {
  return (
    <div>
      <dt className="text-xs font-medium uppercase tracking-wide text-slate-500 dark:text-slate-400">{label}</dt>
      <dd className="mt-0.5 text-sm font-medium text-slate-900 dark:text-slate-100">{value ?? '—'}</dd>
    </div>
  );
}

export function ScorePill({ score }) {
  if (score === null || score === undefined) return <span className="text-slate-400">—</span>;
  return <span className={`text-sm font-semibold tabular-nums ${scoreColor(score)}`}>{Number(score).toFixed(1)}</span>;
}

export function StatusChip({ status }) {
  return <span className={`chip ${statusClass(status)}`}>{titleCase(status)}</span>;
}
