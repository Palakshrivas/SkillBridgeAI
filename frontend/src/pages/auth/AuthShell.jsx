import { Activity, Bot, Moon, Sparkles, Sun, Target, Briefcase } from 'lucide-react';
import { Link } from 'react-router-dom';
import { useTheme } from '../../context/ThemeContext.jsx';

const HIGHLIGHTS = [
  {
    icon: Target,
    title: 'Skill Gap Analyzer',
    text: 'See the distance between what you know in theory and what you can actually build — measured from real evidence.',
  },
  {
    icon: Bot,
    title: 'AI Coding Mentor',
    text: 'Debug, get progressive hints and improve your code with a mentor that guides instead of handing over answers.',
  },
  {
    icon: Briefcase,
    title: 'Real-World Project Engine',
    text: 'Generate industry-style projects, track milestones and get an honest evaluation of what you shipped.',
  },
];

export default function AuthShell({ title, subtitle, children, footer }) {
  const { theme, toggleTheme } = useTheme();
  return (
    <div className="flex min-h-screen bg-slate-50 dark:bg-slate-950">
      {/* Brand / marketing panel */}
      <aside className="relative hidden w-[46%] max-w-[620px] flex-col justify-between overflow-hidden bg-gradient-to-br from-brand-700 via-brand-800 to-violet-900 px-10 py-12 text-white lg:flex xl:px-14">
        <div className="pointer-events-none absolute -right-24 -top-24 h-80 w-80 rounded-full bg-violet-500/30 blur-3xl" />
        <div className="pointer-events-none absolute -bottom-32 -left-20 h-96 w-96 rounded-full bg-brand-400/20 blur-3xl" />

        <div className="relative">
          <Link to="/" className="inline-flex items-center gap-3">
            <span className="flex h-11 w-11 items-center justify-center rounded-2xl bg-white/15 ring-1 ring-white/25 backdrop-blur">
              <Activity className="h-6 w-6" strokeWidth={2.5} />
            </span>
            <span className="text-lg font-bold tracking-tight">
              SkillBridge <span className="text-brand-200">AI</span>
            </span>
          </Link>

          <h1 className="mt-14 max-w-md text-4xl font-bold leading-[1.15] tracking-tight xl:text-[42px]">
            Turn what you know into what you can <span className="bg-gradient-to-r from-brand-200 to-violet-200 bg-clip-text text-transparent">prove.</span>
          </h1>
          <p className="mt-4 max-w-md text-base leading-relaxed text-brand-100/85">
            A career-readiness platform for students: evidence-based skill diagnostics, guided coding practice and real project experience — not vanity scores.
          </p>

          <ul className="mt-10 space-y-5">
            {HIGHLIGHTS.map(({ icon: Icon, title: t, text }) => (
              <li key={t} className="flex gap-3.5">
                <span className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-white/10 ring-1 ring-white/15">
                  <Icon className="h-[18px] w-[18px]" />
                </span>
                <div>
                  <p className="text-sm font-semibold">{t}</p>
                  <p className="mt-0.5 max-w-sm text-[13px] leading-relaxed text-brand-100/75">{text}</p>
                </div>
              </li>
            ))}
          </ul>
        </div>

        <p className="relative mt-10 flex items-center gap-2 text-xs text-brand-100/70">
          <Sparkles className="h-3.5 w-3.5" />
          Every score is derived from activities you actually complete on the platform.
        </p>
      </aside>

      {/* Form panel */}
      <main className="relative flex flex-1 flex-col justify-center px-5 py-10 sm:px-10">
        <button
          type="button"
          onClick={toggleTheme}
          className="absolute right-4 top-4 rounded-xl p-2.5 text-slate-500 hover:bg-slate-100 hover:text-slate-700 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-200"
          aria-label="Toggle theme"
          title={theme === 'dark' ? 'Light theme' : 'Dark theme'}
        >
          {theme === 'dark' ? <Sun className="h-[18px] w-[18px]" /> : <Moon className="h-[18px] w-[18px]" />}
        </button>

        <div className="mx-auto w-full max-w-md">
          <div className="mb-8 flex items-center gap-3 lg:hidden">
            <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-gradient-to-br from-brand-500 to-violet-600 text-white shadow-glow">
              <Activity className="h-5 w-5" strokeWidth={2.5} />
            </span>
            <span className="text-base font-bold tracking-tight text-slate-900 dark:text-white">
              SkillBridge <span className="text-brand-600 dark:text-brand-400">AI</span>
            </span>
          </div>

          <h2 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white sm:text-3xl">{title}</h2>
          {subtitle && <p className="mt-2 text-sm text-slate-500 dark:text-slate-400">{subtitle}</p>}

          <div className="mt-8">{children}</div>
          {footer && <div className="mt-6 text-center text-sm text-slate-500 dark:text-slate-400">{footer}</div>}
        </div>
      </main>
    </div>
  );
}
