import { useEffect, useMemo, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  Activity,
  BarChart3,
  Bot,
  Briefcase,
  ClipboardCheck,
  Code2,
  FileSearch,
  GitBranch,
  LayoutDashboard,
  LogOut,
  Map,
  Menu,
  Moon,
  Settings,
  ShieldCheck,
  Sparkles,
  Sun,
  Target,
  UserRound,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext.jsx';
import { useTheme } from '../context/ThemeContext.jsx';
import { usePlatform } from '../context/PlatformContext.jsx';
import { DemoBadge } from './ui.jsx';

const NAV_SECTIONS = [
  {
    label: 'Overview',
    items: [
      { to: '/', label: 'Dashboard', icon: LayoutDashboard, end: true },
      { to: '/assessment', label: 'Skill Assessment', icon: ClipboardCheck },
    ],
  },
  {
    label: 'Core innovations',
    items: [
      { to: '/skill-gap', label: 'Skill Gap Analyzer', icon: Target },
      { to: '/mentor', label: 'AI Coding Mentor', icon: Bot },
      { to: '/project-engine', label: 'Project Engine', icon: Briefcase },
    ],
  },
  {
    label: 'Practice & growth',
    items: [
      { to: '/roadmap', label: 'Learning Roadmap', icon: Map },
      { to: '/coding-lab', label: 'Coding Lab', icon: Code2 },
      { to: '/simulator', label: 'Industry Simulator', icon: GitBranch },
      { to: '/code-review', label: 'Code Review', icon: FileSearch },
    ],
  },
  {
    label: 'Showcase',
    items: [
      { to: '/portfolio', label: 'My Portfolio', icon: UserRound },
      { to: '/reports', label: 'Progress Reports', icon: BarChart3 },
    ],
  },
];

const ADMIN_ITEM = { to: '/admin', label: 'Admin Dashboard', icon: ShieldCheck };

function Brand({ compact = false }) {
  return (
    <div className="flex items-center gap-3">
      <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-gradient-to-br from-brand-500 via-brand-600 to-violet-600 text-white shadow-glow">
        <Activity className="h-5 w-5" strokeWidth={2.5} />
      </div>
      {!compact && (
        <div className="leading-tight">
          <p className="text-[15px] font-bold tracking-tight text-slate-900 dark:text-white">
            SkillBridge <span className="text-brand-600 dark:text-brand-400">AI</span>
          </p>
          <p className="text-[11px] font-medium text-slate-500 dark:text-slate-400">Career readiness platform</p>
        </div>
      )}
    </div>
  );
}

function SidebarLink({ item, onNavigate }) {
  const Icon = item.icon;
  return (
    <NavLink
      to={item.to}
      end={item.end}
      onClick={onNavigate}
      className={({ isActive }) =>
        `group flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition ${
          isActive
            ? 'bg-brand-50 text-brand-700 shadow-sm ring-1 ring-inset ring-brand-600/10 dark:bg-brand-500/15 dark:text-brand-200 dark:ring-brand-400/20'
            : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800/70 dark:hover:text-slate-100'
        }`
      }
    >
      {({ isActive }) => (
        <>
          <Icon className={`h-[18px] w-[18px] shrink-0 ${isActive ? 'text-brand-600 dark:text-brand-300' : 'text-slate-400 group-hover:text-slate-600 dark:group-hover:text-slate-200'}`} />
          <span className="truncate">{item.label}</span>
        </>
      )}
    </NavLink>
  );
}

function SidebarContent({ onNavigate }) {
  const { user, isAdmin } = useAuth();
  const { aiLive, judge0Configured, status } = usePlatform();
  return (
    <div className="flex h-full flex-col">
      <div className="flex h-16 shrink-0 items-center justify-between px-5">
        <Brand />
      </div>
      <nav className="thin-scroll flex-1 space-y-6 overflow-y-auto px-3 pb-4 pt-2">
        {isAdmin ? (
          <>
            <div>
              <p className="mb-1.5 px-3 text-[11px] font-semibold uppercase tracking-wider text-slate-400 dark:text-slate-500">Administration</p>
              <div className="space-y-0.5">
                <SidebarLink item={ADMIN_ITEM} onNavigate={onNavigate} />
              </div>
            </div>
            <div>
              <p className="mb-1.5 px-3 text-[11px] font-semibold uppercase tracking-wider text-slate-400 dark:text-slate-500">Account</p>
              <div className="space-y-0.5">
                <SidebarLink item={{ to: '/settings', label: 'Settings', icon: Settings }} onNavigate={onNavigate} />
              </div>
            </div>
            <p className="px-3 text-[11px] leading-relaxed text-slate-400 dark:text-slate-500">
              You are signed in as an administrator. Student-facing modules live in the student experience — sign in with a student account to explore them.
            </p>
          </>
        ) : (
          <>
            {NAV_SECTIONS.map((section) => (
              <div key={section.label}>
                <p className="mb-1.5 px-3 text-[11px] font-semibold uppercase tracking-wider text-slate-400 dark:text-slate-500">{section.label}</p>
                <div className="space-y-0.5">
                  {section.items.map((item) => (
                    <SidebarLink key={item.to} item={item} onNavigate={onNavigate} />
                  ))}
                </div>
              </div>
            ))}
            <div>
              <p className="mb-1.5 px-3 text-[11px] font-semibold uppercase tracking-wider text-slate-400 dark:text-slate-500">Account</p>
              <div className="space-y-0.5">
                <SidebarLink item={{ to: '/settings', label: 'Settings', icon: Settings }} onNavigate={onNavigate} />
              </div>
            </div>
          </>
        )}
      </nav>

      <div className="shrink-0 border-t border-slate-200 p-4 dark:border-slate-800">
        <div className="rounded-xl bg-slate-50 p-3.5 dark:bg-slate-800/60">
          <div className="flex items-center gap-2 text-xs font-semibold text-slate-700 dark:text-slate-200">
            <Sparkles className="h-3.5 w-3.5 text-brand-500" /> Runtime mode
          </div>
          <dl className="mt-2.5 space-y-1.5 text-xs">
            <div className="flex items-center justify-between gap-2">
              <dt className="text-slate-500 dark:text-slate-400">AI provider</dt>
              <dd className={`chip ${aiLive ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300' : 'bg-amber-50 text-amber-800 dark:bg-amber-500/10 dark:text-amber-300'}`}>
                {aiLive ? 'Live' : 'Demo engine'}
              </dd>
            </div>
            <div className="flex items-center justify-between gap-2">
              <dt className="text-slate-500 dark:text-slate-400">Code execution</dt>
              <dd className={`chip ${judge0Configured ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300' : 'bg-amber-50 text-amber-800 dark:bg-amber-500/10 dark:text-amber-300'}`}>
                {judge0Configured ? 'Judge0' : 'Static only'}
              </dd>
            </div>
          </dl>
          {status?.notice && !aiLive && (
            <p className="mt-2.5 text-[11px] leading-snug text-slate-500 dark:text-slate-400">
              Demo paths are clearly labelled everywhere and never presented as live AI or real execution.
            </p>
          )}
        </div>
        {user?.demo && (
          <p className="mt-2.5 px-1 text-[11px] text-amber-700 dark:text-amber-400">Signed in with a labelled demo account.</p>
        )}
      </div>
    </div>
  );
}

export default function DashboardLayout() {
  const [mobileOpen, setMobileOpen] = useState(false);
  const [userMenu, setUserMenu] = useState(false);
  const { user, logout, isAdmin } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const { aiLive } = usePlatform();
  const location = useLocation();
  const navigate = useNavigate();

  const title = useMemo(() => {
    const all = [...NAV_SECTIONS.flatMap((s) => s.items), ADMIN_ITEM, { to: '/settings', label: 'Settings' }];
    if (location.pathname.startsWith('/admin')) return 'Admin Dashboard';
    const exact = all.find((i) => i.to === location.pathname);
    if (exact) return exact.label;
    const prefix = all.filter((i) => i.to !== '/' && location.pathname.startsWith(i.to)).sort((a, b) => b.to.length - a.to.length)[0];
    return prefix?.label || 'SkillBridge AI';
  }, [location.pathname]);

  useEffect(() => {
    setMobileOpen(false);
    setUserMenu(false);
  }, [location.pathname]);

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  const initials = (user?.fullName || 'S')
    .split(' ')
    .map((p) => p[0])
    .slice(0, 2)
    .join('')
    .toUpperCase();

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 dark:bg-slate-950 dark:text-slate-100">
      {/* Desktop sidebar */}
      <aside className="fixed inset-y-0 left-0 z-30 hidden w-72 border-r border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900 lg:block">
        <SidebarContent />
      </aside>

      {/* Mobile drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 lg:hidden">
          <div className="absolute inset-0 bg-slate-950/50 backdrop-blur-sm" onClick={() => setMobileOpen(false)} aria-hidden="true" />
          <aside className="absolute inset-y-0 left-0 w-72 max-w-[85vw] animate-fade-in bg-white shadow-2xl dark:bg-slate-900">
            <button
              type="button"
              className="absolute right-3 top-4 rounded-lg p-2 text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800"
              onClick={() => setMobileOpen(false)}
              aria-label="Close navigation"
            >
              <X className="h-5 w-5" />
            </button>
            <SidebarContent onNavigate={() => setMobileOpen(false)} />
          </aside>
        </div>
      )}

      <div className="lg:pl-72">
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between gap-3 border-b border-slate-200 bg-white/85 px-4 backdrop-blur-md dark:border-slate-800 dark:bg-slate-900/85 sm:px-6 lg:px-8">
          <div className="flex min-w-0 items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              className="rounded-xl p-2 text-slate-600 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800 lg:hidden"
              aria-label="Open navigation"
            >
              <Menu className="h-5 w-5" />
            </button>
            <h2 className="truncate text-sm font-semibold text-slate-700 dark:text-slate-200">{title}</h2>
            <span className={`chip hidden sm:inline-flex ${aiLive ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300' : 'bg-amber-50 text-amber-800 dark:bg-amber-500/10 dark:text-amber-300'}`}>
              {aiLive ? 'AI live' : 'Demo AI'}
            </span>
            {user?.demo && <span className="hidden md:inline-flex"><DemoBadge /></span>}
          </div>

          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={toggleTheme}
              className="rounded-xl p-2.5 text-slate-500 hover:bg-slate-100 hover:text-slate-700 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-200"
              aria-label={theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}
              title={theme === 'dark' ? 'Light theme' : 'Dark theme'}
            >
              {theme === 'dark' ? <Sun className="h-[18px] w-[18px]" /> : <Moon className="h-[18px] w-[18px]" />}
            </button>

            <div className="relative">
              <button
                type="button"
                onClick={() => setUserMenu((v) => !v)}
                className="flex items-center gap-2.5 rounded-xl p-1.5 pr-2 hover:bg-slate-100 dark:hover:bg-slate-800"
                aria-haspopup="menu"
                aria-expanded={userMenu}
              >
                <span className="flex h-8 w-8 items-center justify-center rounded-full bg-gradient-to-br from-brand-500 to-violet-500 text-xs font-bold text-white">{initials}</span>
                <span className="hidden text-left sm:block">
                  <span className="block max-w-[140px] truncate text-sm font-semibold leading-tight text-slate-800 dark:text-slate-100">{user?.fullName}</span>
                  <span className="block text-[11px] leading-tight text-slate-500 dark:text-slate-400">{isAdmin ? 'Administrator' : 'Student'}</span>
                </span>
              </button>
              {userMenu && (
                <>
                  <div className="fixed inset-0 z-10" onClick={() => setUserMenu(false)} aria-hidden="true" />
                  <div className="absolute right-0 z-20 mt-2 w-64 animate-fade-in rounded-xl border border-slate-200 bg-white p-2 shadow-xl dark:border-slate-700 dark:bg-slate-900" role="menu">
                    <div className="border-b border-slate-100 px-2.5 pb-2.5 pt-1.5 dark:border-slate-800">
                      <p className="truncate text-sm font-semibold text-slate-900 dark:text-white">{user?.fullName}</p>
                      <p className="truncate text-xs text-slate-500 dark:text-slate-400">{user?.email}</p>
                      <p className="mt-1 text-[11px] text-slate-400">{(user?.roles || []).join(', ')}</p>
                    </div>
                    <button
                      type="button"
                      role="menuitem"
                      onClick={() => navigate('/settings')}
                      className="mt-1 flex w-full items-center gap-2.5 rounded-lg px-2.5 py-2 text-sm text-slate-700 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800"
                    >
                      <Settings className="h-4 w-4" /> Settings
                    </button>
                    <button
                      type="button"
                      role="menuitem"
                      onClick={handleLogout}
                      className="flex w-full items-center gap-2.5 rounded-lg px-2.5 py-2 text-sm text-rose-600 hover:bg-rose-50 dark:text-rose-400 dark:hover:bg-rose-500/10"
                    >
                      <LogOut className="h-4 w-4" /> Sign out
                    </button>
                  </div>
                </>
              )}
            </div>
          </div>
        </header>

        <main className="mx-auto w-full max-w-[1400px] px-4 py-6 sm:px-6 lg:px-8 lg:py-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
