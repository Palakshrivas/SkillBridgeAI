import { Activity, Bot, Briefcase, CheckCircle2, ShieldCheck, Sparkles, Target } from 'lucide-react';
import { Link } from 'react-router-dom';

const HIGHLIGHTS = [
  {
    icon: Target,
    title: 'Skill Gap Analyzer',
    text: 'Measure the real gap between theory and what you can actually build.',
  },
  {
    icon: Bot,
    title: 'AI Coding Mentor',
    text: 'Debug your code with progressive hints instead of handed-over answers.',
  },
  {
    icon: Briefcase,
    title: 'Real-World Project Engine',
    text: 'Ship industry-style projects with milestones and honest evaluation.',
  },
];

export default function AuthShell({ title, subtitle, children, footer }) {
  return (
    <div className="auth-surface dark relative min-h-screen overflow-hidden bg-[#070a15] text-slate-100">
      {/* Ambient background */}
      <div className="auth-backdrop pointer-events-none absolute inset-0" />
      <div className="auth-grid pointer-events-none absolute inset-0" />
      <div className="pointer-events-none absolute -left-48 top-1/3 h-[460px] w-[460px] rounded-full bg-brand-600/25 blur-[140px]" />
      <div className="pointer-events-none absolute -right-40 -bottom-24 h-[420px] w-[420px] rounded-full bg-violet-600/20 blur-[140px]" />
      <div className="pointer-events-none absolute inset-x-0 top-0 h-px bg-gradient-to-r from-transparent via-brand-400/40 to-transparent" />

      <div className="relative mx-auto flex min-h-screen w-full max-w-[1560px]">
        {/* Brand / marketing panel */}
        <aside className="auth-aside hidden w-[45%] max-w-[720px] flex-col overflow-y-auto border-r border-white/[0.06] px-8 py-8 md:flex lg:w-[48%] lg:px-12 lg:py-10 xl:w-[52%] xl:px-16 xl:py-12">
          <Link to="/login" className="inline-flex w-fit shrink-0 items-center gap-3">
            <span className="flex h-11 w-11 items-center justify-center rounded-2xl bg-gradient-to-br from-brand-500 to-violet-500 text-white shadow-glow ring-1 ring-white/20">
              <Activity className="h-5 w-5" strokeWidth={2.5} />
            </span>
            <span className="text-[17px] font-bold tracking-tight">
              SkillBridge <span className="text-brand-300">AI</span>
            </span>
          </Link>

          <div className="flex flex-1 flex-col justify-center py-6">
            <div className="max-w-[600px]">
            <span className="inline-flex items-center gap-2 rounded-full border border-white/10 bg-white/[0.04] px-3.5 py-1.5 text-[11px] font-semibold uppercase tracking-[0.18em] text-brand-200">
              <Sparkles className="h-3.5 w-3.5" />
              Career readiness platform
            </span>

            <h1 className="mt-5 text-[clamp(2rem,3.2vw,3.4rem)] font-extrabold leading-[1.07] tracking-[-0.035em]">
              Turn what you know into what you can{' '}
              <span className="bg-gradient-to-r from-brand-300 via-violet-300 to-fuchsia-300 bg-clip-text text-transparent">
                prove.
              </span>
            </h1>

            <p className="mt-4 max-w-[500px] text-[15px] leading-7 text-slate-400">
              Evidence-based skill diagnostics, guided coding practice and real project experience — not vanity scores.
            </p>

            <div className="mt-7 space-y-2.5">
              {HIGHLIGHTS.map(({ icon: Icon, title: t, text }) => (
                <div
                  key={t}
                  className="group flex gap-3.5 rounded-2xl border border-white/[0.07] bg-white/[0.025] p-3.5 transition duration-200 hover:border-brand-400/30 hover:bg-white/[0.05]"
                >
                  <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-brand-500/25 to-violet-500/20 text-brand-200 ring-1 ring-inset ring-white/10">
                    <Icon className="h-[17px] w-[17px]" />
                  </span>
                  <div className="min-w-0">
                    <p className="text-[13.5px] font-semibold text-slate-100">{t}</p>
                    <p className="mt-0.5 line-clamp-2 text-[12.5px] leading-5 text-slate-400">{text}</p>
                  </div>
                </div>
              ))}
            </div>
            </div>
          </div>

          <div className="hidden flex-wrap items-center gap-x-6 gap-y-2 border-t border-white/[0.06] pt-5 text-[11px] text-slate-500 lg:flex">
            <span className="flex items-center gap-1.5">
              <CheckCircle2 className="h-3.5 w-3.5 text-emerald-400/80" />
              Evidence-based scoring
            </span>
            <span className="flex items-center gap-1.5">
              <ShieldCheck className="h-3.5 w-3.5 text-brand-300/80" />
              BCrypt + JWT security
            </span>
            <span className="ml-auto">SkillBridge AI v1.0</span>
          </div>
        </aside>

        {/* Form panel */}
        <main className="relative flex flex-1 items-center justify-center px-4 py-6 sm:px-7 sm:py-8 lg:px-12 lg:py-10">
          <div className="auth-rise w-full max-w-[560px]">
            <div className="mb-6 flex items-center gap-3 md:hidden">
              <span className="flex h-11 w-11 items-center justify-center rounded-2xl bg-gradient-to-br from-brand-500 to-violet-500 text-white shadow-glow ring-1 ring-white/20">
                <Activity className="h-5 w-5" strokeWidth={2.5} />
              </span>
              <div>
                <span className="block text-[17px] font-bold tracking-tight text-white">
                  SkillBridge <span className="text-brand-300">AI</span>
                </span>
                <span className="block text-[11px] text-slate-400">Career readiness platform</span>
              </div>
            </div>

            <div className="relative overflow-hidden rounded-[26px] border border-white/10 bg-white/[0.045] p-6 shadow-[0_30px_90px_-38px_rgba(2,6,23,0.95)] backdrop-blur-2xl sm:p-7">
              <span className="pointer-events-none absolute inset-x-10 top-0 h-px bg-gradient-to-r from-transparent via-brand-400/70 to-transparent" />
              <span className="pointer-events-none absolute -right-16 -top-16 h-40 w-40 rounded-full bg-brand-500/15 blur-3xl" />

              <div className="relative mb-5">
                <div className="flex items-center justify-between gap-4">
                  <span className="text-[11px] font-semibold uppercase tracking-[0.18em] text-brand-300">
                    Account access
                  </span>
                  <span className="inline-flex items-center gap-1.5 rounded-full border border-emerald-400/25 bg-emerald-400/10 px-2.5 py-1 text-[10px] font-semibold uppercase tracking-wide text-emerald-300">
                    <ShieldCheck className="h-3 w-3" />
                    Secure
                  </span>
                </div>
                <h2 className="mt-2.5 text-[clamp(1.75rem,2.6vw,2.15rem)] font-bold leading-tight tracking-[-0.025em] text-white">
                  {title}
                </h2>
                {subtitle && <p className="mt-2 text-[14px] leading-6 text-slate-400">{subtitle}</p>}
              </div>

              <div className="relative">{children}</div>
            </div>

            {footer && <div className="mt-5 text-center text-[14px] text-slate-400">{footer}</div>}

            <p className="mt-3 text-center text-[11px] leading-5 text-slate-600">
              Protected by BCrypt password hashing and short-lived JWT sessions.
            </p>
          </div>
        </main>
      </div>
    </div>
  );
}
