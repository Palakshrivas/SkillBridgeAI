import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, KeyRound, Mail } from 'lucide-react';
import AuthShell from './AuthShell.jsx';
import api, { errorMessage } from '../../lib/api.js';
import { Alert, Spinner } from '../../components/ui.jsx';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [result, setResult] = useState(null);

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const { data } = await api.post('/auth/forgot-password', { email: email.trim() });
      setResult(data);
    } catch (err) {
      setError(errorMessage(err, 'Unable to process the request. Please try again.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell
      title="Reset your password"
      subtitle="Enter the email linked to your SkillBridge account and we will generate reset instructions."
      footer={
        <Link to="/login" className="link inline-flex items-center gap-1.5">
          <ArrowLeft className="h-4 w-4" /> Back to sign in
        </Link>
      }
    >
      {!result ? (
        <form onSubmit={submit} className="space-y-5" noValidate>
          {error && <Alert tone="error">{error}</Alert>}
          <div>
            <label className="label" htmlFor="email">
              Email address
            </label>
            <input
              id="email"
              type="email"
              required
              className="input"
              placeholder="you@college.edu"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
          </div>
          <button type="submit" className="btn-primary w-full" disabled={busy}>
            {busy ? <Spinner className="h-4 w-4" /> : <Mail className="h-4 w-4" />}
            {busy ? 'Generating…' : 'Send reset instructions'}
          </button>
        </form>
      ) : (
        <div className="space-y-4">
          <Alert tone="success" title="Request received">
            {result.message}
          </Alert>

          {result.devResetToken ? (
            <div className="rounded-2xl border border-amber-300 bg-amber-50 p-4 dark:border-amber-500/30 dark:bg-amber-500/10">
              <p className="flex items-center gap-2 text-sm font-semibold text-amber-900 dark:text-amber-200">
                <KeyRound className="h-4 w-4" /> Development / demo mode — no email provider is configured
              </p>
              <p className="mt-1 text-xs leading-relaxed text-amber-800 dark:text-amber-300">
                {result.devNotice || 'In production this token would be emailed. Here it is returned directly so you can test the reset flow.'}
              </p>
              <div className="mt-3 flex flex-col gap-2 sm:flex-row sm:items-center">
                <code className="flex-1 break-all rounded-lg border border-amber-300/70 bg-white px-3 py-2 font-mono text-xs text-amber-900 dark:border-amber-500/30 dark:bg-slate-900 dark:text-amber-200">
                  {result.devResetToken}
                </code>
                <Link to={`/reset-password?token=${encodeURIComponent(result.devResetToken)}`} className="btn-secondary shrink-0">
                  Use this token
                </Link>
              </div>
            </div>
          ) : (
            <p className="text-sm text-slate-500 dark:text-slate-400">
              If an account exists for that email, a reset token has been generated. Check your inbox for instructions.
            </p>
          )}
        </div>
      )}
    </AuthShell>
  );
}
