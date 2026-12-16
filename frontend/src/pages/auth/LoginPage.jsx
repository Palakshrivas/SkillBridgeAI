import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { AlertCircle, Eye, EyeOff, LogIn, ShieldCheck, Users } from 'lucide-react';
import AuthShell from './AuthShell.jsx';
import { useAuth } from '../../context/AuthContext.jsx';
import { usePlatform } from '../../context/PlatformContext.jsx';
import { Alert, Spinner } from '../../components/ui.jsx';
import { errorMessage } from '../../lib/api.js';

export default function LoginPage() {
  const { login } = useAuth();
  const { aiLive } = usePlatform();
  const navigate = useNavigate();
  const location = useLocation();
  const [form, setForm] = useState({ email: '', password: '' });
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const goAfterLogin = (user) => {
    if (user?.roles?.includes('ADMIN')) {
      navigate('/admin', { replace: true });
      return;
    }
    if (!user?.onboardingCompleted) {
      navigate('/onboarding', { replace: true });
      return;
    }
    const from = location.state?.from;
    navigate(from && from !== '/login' && !from.startsWith('/admin') ? from : '/', { replace: true });
  };

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const user = await login(form.email.trim(), form.password);
      goAfterLogin(user);
    } catch (err) {
      setError(errorMessage(err, 'Unable to sign in. Check your email and password.'));
    } finally {
      setBusy(false);
    }
  };

  const fillDemo = (email, password) => {
    setForm({ email, password });
    setError('');
  };

  return (
    <AuthShell
      title="Welcome back"
      subtitle="Sign in to continue building evidence for your career readiness."
      footer={
        <>
          New to SkillBridge AI?{' '}
          <Link to="/register" className="link">
            Create a student account
          </Link>
        </>
      }
    >
      <form onSubmit={submit} className="space-y-5" noValidate>
        {location.state?.notice && !error && <Alert tone="info">{location.state.notice}</Alert>}
        {error && (
          <Alert tone="error">
            <span className="flex items-center gap-2">
              <AlertCircle className="h-4 w-4" /> {error}
            </span>
          </Alert>
        )}

        <div>
          <label className="label" htmlFor="email">
            Email address
          </label>
          <input
            id="email"
            type="email"
            autoComplete="email"
            required
            className="input"
            placeholder="you@college.edu"
            value={form.email}
            onChange={(e) => setForm({ ...form, email: e.target.value })}
          />
        </div>

        <div>
          <div className="mb-1.5 flex items-center justify-between">
            <label className="label !mb-0" htmlFor="password">
              Password
            </label>
            <Link to="/forgot-password" className="text-xs font-medium text-brand-600 hover:underline dark:text-brand-400">
              Forgot password?
            </Link>
          </div>
          <div className="relative">
            <input
              id="password"
              type={showPassword ? 'text' : 'password'}
              autoComplete="current-password"
              required
              className="input pr-11"
              placeholder="Enter your password"
              value={form.password}
              onChange={(e) => setForm({ ...form, password: e.target.value })}
            />
            <button
              type="button"
              className="absolute inset-y-0 right-0 flex items-center px-3.5 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200"
              onClick={() => setShowPassword((v) => !v)}
              aria-label={showPassword ? 'Hide password' : 'Show password'}
            >
              {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>
        </div>

        <button type="submit" className="btn-primary w-full" disabled={busy}>
          {busy ? <Spinner className="h-4 w-4" /> : <LogIn className="h-4 w-4" />}
          {busy ? 'Signing in…' : 'Sign in'}
        </button>
      </form>

      <div className="mt-7 rounded-2xl border border-slate-200 bg-white/70 p-4 dark:border-slate-800 dark:bg-slate-900/60">
        <p className="text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">Seeded demo accounts</p>
        <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
          Labelled demo data for showcasing the platform. The demo journey was produced by deterministic demo engines
          {aiLive ? '' : ' (no live AI provider is configured)'}.
        </p>
        <div className="mt-3 grid gap-2 sm:grid-cols-2">
          <button
            type="button"
            onClick={() => fillDemo('demo.student@skillbridge.ai', 'Demo@1234')}
            className="flex items-start gap-2.5 rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-left transition hover:border-brand-300 hover:bg-brand-50/50 dark:border-slate-700 dark:bg-slate-900 dark:hover:border-brand-500/50 dark:hover:bg-brand-500/10"
          >
            <Users className="mt-0.5 h-4 w-4 shrink-0 text-brand-600 dark:text-brand-400" />
            <span>
              <span className="block text-sm font-semibold text-slate-800 dark:text-slate-100">Demo Student</span>
              <span className="block text-[11px] text-slate-500 dark:text-slate-400">demo.student@skillbridge.ai</span>
            </span>
          </button>
          <button
            type="button"
            onClick={() => fillDemo('admin@skillbridge.ai', 'Admin@1234')}
            className="flex items-start gap-2.5 rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-left transition hover:border-brand-300 hover:bg-brand-50/50 dark:border-slate-700 dark:bg-slate-900 dark:hover:border-brand-500/50 dark:hover:bg-brand-500/10"
          >
            <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-violet-600 dark:text-violet-400" />
            <span>
              <span className="block text-sm font-semibold text-slate-800 dark:text-slate-100">Administrator</span>
              <span className="block text-[11px] text-slate-500 dark:text-slate-400">admin@skillbridge.ai</span>
            </span>
          </button>
        </div>
        <p className="mt-2.5 text-[11px] text-slate-400">Click a card to prefill the form — passwords are Demo@1234 and Admin@1234.</p>
      </div>
    </AuthShell>
  );
}
