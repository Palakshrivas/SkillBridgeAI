import { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, LockKeyhole } from 'lucide-react';
import AuthShell from './AuthShell.jsx';
import api, { errorMessage } from '../../lib/api.js';
import { Alert, Spinner } from '../../components/ui.jsx';

export default function ResetPasswordPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const [token, setToken] = useState(params.get('token') || '');
  const [form, setForm] = useState({ newPassword: '', confirmPassword: '' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [done, setDone] = useState(false);

  useEffect(() => {
    const fromQuery = params.get('token');
    if (fromQuery) setToken(fromQuery);
  }, [params]);

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    if (!token.trim()) {
      setError('Paste the reset token you received.');
      return;
    }
    if (form.newPassword.length < 8) {
      setError('New password must be at least 8 characters long.');
      return;
    }
    if (form.newPassword !== form.confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    setBusy(true);
    try {
      await api.post('/auth/reset-password', { token: token.trim(), newPassword: form.newPassword });
      setDone(true);
    } catch (err) {
      setError(errorMessage(err, 'Unable to reset your password. The token may have expired.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell
      title="Choose a new password"
      subtitle="Reset tokens are single-use and expire after 30 minutes."
      footer={
        <Link to="/login" className="link inline-flex items-center gap-1.5">
          <ArrowLeft className="h-4 w-4" /> Back to sign in
        </Link>
      }
    >
      {done ? (
        <div className="space-y-4">
          <Alert tone="success" title="Password updated">
            <span className="flex items-center gap-2">
              <CheckCircle2 className="h-4 w-4" /> Your password has been reset. You can now sign in with the new password.
            </span>
          </Alert>
          <button type="button" className="btn-primary w-full" onClick={() => navigate('/login', { replace: true })}>
            Go to sign in
          </button>
        </div>
      ) : (
        <form onSubmit={submit} className="space-y-5" noValidate>
          {error && <Alert tone="error">{error}</Alert>}
          <div>
            <label className="label" htmlFor="token">
              Reset token
            </label>
            <input
              id="token"
              type="text"
              className="input font-mono text-xs"
              placeholder="Paste your reset token"
              value={token}
              onChange={(e) => setToken(e.target.value)}
            />
          </div>
          <div>
            <label className="label" htmlFor="newPassword">
              New password
            </label>
            <input
              id="newPassword"
              type="password"
              autoComplete="new-password"
              className="input"
              placeholder="At least 8 characters"
              value={form.newPassword}
              onChange={(e) => setForm({ ...form, newPassword: e.target.value })}
            />
          </div>
          <div>
            <label className="label" htmlFor="confirmPassword">
              Confirm new password
            </label>
            <input
              id="confirmPassword"
              type="password"
              autoComplete="new-password"
              className="input"
              placeholder="Re-enter the new password"
              value={form.confirmPassword}
              onChange={(e) => setForm({ ...form, confirmPassword: e.target.value })}
            />
          </div>
          <button type="submit" className="btn-primary w-full" disabled={busy}>
            {busy ? <Spinner className="h-4 w-4" /> : <LockKeyhole className="h-4 w-4" />}
            {busy ? 'Resetting…' : 'Reset password'}
          </button>
        </form>
      )}
    </AuthShell>
  );
}
