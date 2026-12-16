import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Activity,
  Bot,
  CheckCircle2,
  KeyRound,
  LockKeyhole,
  Moon,
  Palette,
  Save,
  Server,
  Settings as SettingsIcon,
  ShieldCheck,
  Sun,
  Terminal,
  UserRound,
} from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { useAuth } from '../context/AuthContext.jsx';
import { useTheme } from '../context/ThemeContext.jsx';
import { usePlatform } from '../context/PlatformContext.jsx';
import { Alert, Badge, PageHeader, PageLoader, Spinner, Toggle } from '../components/ui.jsx';
import { formatDateTime } from '../lib/format.js';

const EMPTY = {
  fullName: '',
  email: '',
  degree: '',
  college: '',
  branch: '',
  semester: '',
  cgpa: '',
  programmingLanguages: '',
  technicalSkills: '',
  careerGoal: '',
  previousProjects: '',
};

export default function SettingsPage() {
  const { user, isAdmin, logout, refreshUser } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const { status, aiLive, judge0Configured } = usePlatform();
  const navigate = useNavigate();

  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState(EMPTY);
  const [loading, setLoading] = useState(!isAdmin);
  const [error, setError] = useState('');
  const [formError, setFormError] = useState('');
  const [notice, setNotice] = useState('');
  const [saving, setSaving] = useState(false);

  const [pwForm, setPwForm] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });
  const [pwBusy, setPwBusy] = useState(false);
  const [pwError, setPwError] = useState('');
  const [pwNotice, setPwNotice] = useState('');

  const loadProfile = useCallback(async () => {
    if (isAdmin) {
      setLoading(false);
      return;
    }
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get('/profile');
      setProfile(data);
      setForm({
        fullName: data.fullName || '',
        email: data.email || '',
        degree: data.degree || '',
        college: data.college || '',
        branch: data.branch || '',
        semester: data.semester ?? '',
        cgpa: data.cgpa ?? '',
        programmingLanguages: (data.programmingLanguages || []).join(', '),
        technicalSkills: (data.technicalSkills || []).join(', '),
        careerGoal: data.careerGoal || '',
        previousProjects: data.previousProjects || '',
      });
    } catch (err) {
      setError(errorMessage(err, 'Unable to load your profile.'));
    } finally {
      setLoading(false);
    }
  }, [isAdmin]);

  useEffect(() => {
    loadProfile();
  }, [loadProfile]);

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const saveProfile = async (e) => {
    e.preventDefault();
    setFormError('');
    setNotice('');
    if (!form.fullName.trim() || !form.email.trim()) {
      setFormError('Full name and email are required.');
      return;
    }
    if (form.semester !== '' && (Number(form.semester) < 1 || Number(form.semester) > 12)) {
      setFormError('Semester must be between 1 and 12.');
      return;
    }
    if (form.cgpa !== '' && (Number(form.cgpa) < 0 || Number(form.cgpa) > 10)) {
      setFormError('CGPA must be between 0 and 10.');
      return;
    }
    const emailChanged = profile && form.email.trim().toLowerCase() !== (profile.email || '').toLowerCase();
    setSaving(true);
    try {
      const payload = {
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        degree: form.degree.trim(),
        college: form.college.trim(),
        branch: form.branch.trim(),
        semester: form.semester === '' ? null : Number(form.semester),
        cgpa: form.cgpa === '' ? null : Number(form.cgpa),
        programmingLanguages: form.programmingLanguages.split(',').map((s) => s.trim()).filter(Boolean),
        technicalSkills: form.technicalSkills.split(',').map((s) => s.trim()).filter(Boolean),
        careerGoal: form.careerGoal.trim(),
        previousProjects: form.previousProjects.trim(),
      };
      const { data } = await api.put('/profile', payload);
      setProfile(data);
      if (emailChanged) {
        // The JWT subject is the email address, so a changed email invalidates the current token.
        logout();
        navigate('/login', { replace: true, state: { notice: 'Email address updated. Please sign in again with your new email.' } });
        return;
      }
      await refreshUser();
      setNotice('Profile saved.');
    } catch (err) {
      setFormError(errorMessage(err, 'Unable to save your profile.'));
    } finally {
      setSaving(false);
    }
  };

  const changePassword = async (e) => {
    e.preventDefault();
    setPwError('');
    setPwNotice('');
    if (!pwForm.currentPassword) {
      setPwError('Enter your current password.');
      return;
    }
    if (pwForm.newPassword.length < 8) {
      setPwError('New password must be at least 8 characters long.');
      return;
    }
    if (pwForm.newPassword !== pwForm.confirmPassword) {
      setPwError('New passwords do not match.');
      return;
    }
    setPwBusy(true);
    try {
      const { data } = await api.post('/profile/change-password', { currentPassword: pwForm.currentPassword, newPassword: pwForm.newPassword });
      setPwNotice(data?.message || 'Password changed successfully.');
      setPwForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
    } catch (err) {
      setPwError(errorMessage(err, 'Unable to change your password.'));
    } finally {
      setPwBusy(false);
    }
  };

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        icon={SettingsIcon}
        title="Settings"
        subtitle="Manage your profile, password, appearance and see which runtime integrations are active for this environment."
      />

      {error && <Alert tone="error">{error}</Alert>}
      {notice && <Alert tone="success">{notice}</Alert>}
      {pwNotice && <Alert tone="success">{pwNotice}</Alert>}

      {loading ? (
        <PageLoader label="Loading your settings…" />
      ) : (
        <div className="grid gap-5 xl:grid-cols-3">
          <div className="space-y-5 xl:col-span-2">
            {/* Profile */}
            {isAdmin ? (
              <section className="card p-6">
                <h2 className="section-title flex items-center gap-2"><ShieldCheck className="h-4 w-4 text-violet-500" /> Administrator account</h2>
                <p className="mt-2 text-sm leading-relaxed text-slate-600 dark:text-slate-400">
                  You are signed in with an administrator account. Administrator accounts do not have a student profile, so student profile settings are not
                  available here. Use the Admin Dashboard to manage users, challenges and readiness weights.
                </p>
                <dl className="mt-4 grid gap-3 sm:grid-cols-2">
                  <div className="card-muted p-3.5"><dt className="text-[11px] font-semibold uppercase tracking-wide text-slate-400">Name</dt><dd className="mt-1 text-sm font-medium text-slate-800 dark:text-slate-100">{user?.fullName}</dd></div>
                  <div className="card-muted p-3.5"><dt className="text-[11px] font-semibold uppercase tracking-wide text-slate-400">Email</dt><dd className="mt-1 break-all text-sm font-medium text-slate-800 dark:text-slate-100">{user?.email}</dd></div>
                  <div className="card-muted p-3.5"><dt className="text-[11px] font-semibold uppercase tracking-wide text-slate-400">Roles</dt><dd className="mt-1 flex flex-wrap gap-1.5">{(user?.roles || []).map((r) => <Badge key={r}>{r}</Badge>)}</dd></div>
                  <div className="card-muted p-3.5"><dt className="text-[11px] font-semibold uppercase tracking-wide text-slate-400">Account type</dt><dd className="mt-1 text-sm font-medium text-slate-800 dark:text-slate-100">{user?.demo ? 'Seeded demo account' : 'Standard account'}</dd></div>
                </dl>
              </section>
            ) : (
              <form onSubmit={saveProfile} className="card space-y-5 p-6">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <h2 className="section-title flex items-center gap-2"><UserRound className="h-4 w-4 text-brand-500" /> Student profile</h2>
                    <p className="muted mt-0.5">Used to personalise projects, mentor explanations and your readiness view. Changing details never creates scores.</p>
                  </div>
                  {profile?.demo && <span className="chip bg-amber-100 text-amber-800 dark:bg-amber-500/15 dark:text-amber-300">Demo account</span>}
                </div>
                {formError && <Alert tone="error">{formError}</Alert>}

                <div className="grid gap-4 sm:grid-cols-2">
                  <div>
                    <label className="label" htmlFor="set-name">Full name *</label>
                    <input id="set-name" className="input" maxLength={120} value={form.fullName} onChange={set('fullName')} required />
                  </div>
                  <div>
                    <label className="label" htmlFor="set-email">Email *</label>
                    <input id="set-email" type="email" className="input" value={form.email} onChange={set('email')} required />
                    <p className="mt-1 text-[11px] text-slate-400">Changing your email signs you out so you can log in with the new address.</p>
                  </div>
                  <div>
                    <label className="label" htmlFor="set-degree">Degree</label>
                    <input id="set-degree" className="input" maxLength={120} placeholder="e.g. B.Tech" value={form.degree} onChange={set('degree')} />
                  </div>
                  <div>
                    <label className="label" htmlFor="set-branch">Branch</label>
                    <input id="set-branch" className="input" maxLength={80} placeholder="e.g. CSE" value={form.branch} onChange={set('branch')} />
                  </div>
                  <div className="sm:col-span-2">
                    <label className="label" htmlFor="set-college">College / university</label>
                    <input id="set-college" className="input" maxLength={160} value={form.college} onChange={set('college')} />
                  </div>
                  <div>
                    <label className="label" htmlFor="set-semester">Semester</label>
                    <input id="set-semester" type="number" min="1" max="12" className="input" value={form.semester} onChange={set('semester')} />
                  </div>
                  <div>
                    <label className="label" htmlFor="set-cgpa">CGPA</label>
                    <input id="set-cgpa" type="number" min="0" max="10" step="0.01" className="input" value={form.cgpa} onChange={set('cgpa')} />
                  </div>
                  <div>
                    <label className="label" htmlFor="set-langs">Programming languages</label>
                    <input id="set-langs" className="input" placeholder="Java, SQL, JavaScript" value={form.programmingLanguages} onChange={set('programmingLanguages')} />
                    <p className="mt-1 text-[11px] text-slate-400">Comma separated.</p>
                  </div>
                  <div>
                    <label className="label" htmlFor="set-skills">Technical skills</label>
                    <input id="set-skills" className="input" placeholder="Java, DSA, SQL, React" value={form.technicalSkills} onChange={set('technicalSkills')} />
                    <p className="mt-1 text-[11px] text-slate-400">Comma separated.</p>
                  </div>
                  <div className="sm:col-span-2">
                    <label className="label" htmlFor="set-goal">Career goal</label>
                    <input id="set-goal" className="input" maxLength={255} placeholder="e.g. Java Full Stack Developer" value={form.careerGoal} onChange={set('careerGoal')} />
                  </div>
                  <div className="sm:col-span-2">
                    <label className="label" htmlFor="set-prev">Previous projects</label>
                    <textarea id="set-prev" rows={3} maxLength={4000} className="input resize-y" value={form.previousProjects} onChange={set('previousProjects')} />
                  </div>
                </div>

                <div className="flex flex-col-reverse items-start justify-between gap-3 border-t border-slate-100 pt-4 dark:border-slate-800 sm:flex-row sm:items-center">
                  <p className="text-[11px] text-slate-400">
                    {profile?.onboardingCompleted ? 'Onboarding complete' : 'Onboarding incomplete — add degree, college and career goal to finish.'} · Learning streak {profile?.learningStreak ?? 0} day(s) · Last active {formatDateTime(profile?.lastActiveAt)}
                  </p>
                  <button type="submit" className="btn-primary shrink-0" disabled={saving}>
                    {saving ? <Spinner className="h-4 w-4" /> : <Save className="h-4 w-4" />} {saving ? 'Saving…' : 'Save changes'}
                  </button>
                </div>
              </form>
            )}

            {/* Password */}
            <form onSubmit={changePassword} className="card space-y-4 p-6">
              <div>
                <h2 className="section-title flex items-center gap-2"><KeyRound className="h-4 w-4 text-amber-500" /> Change password</h2>
                <p className="muted mt-0.5">Passwords are hashed with BCrypt. Use at least 8 characters with a mix of letters, numbers and symbols.</p>
              </div>
              {pwError && <Alert tone="error">{pwError}</Alert>}
              <div className="grid gap-4 sm:grid-cols-3">
                <div>
                  <label className="label" htmlFor="pw-current">Current password</label>
                  <input id="pw-current" type="password" autoComplete="current-password" className="input" value={pwForm.currentPassword} onChange={(e) => setPwForm((f) => ({ ...f, currentPassword: e.target.value }))} />
                </div>
                <div>
                  <label className="label" htmlFor="pw-new">New password</label>
                  <input id="pw-new" type="password" autoComplete="new-password" className="input" value={pwForm.newPassword} onChange={(e) => setPwForm((f) => ({ ...f, newPassword: e.target.value }))} />
                </div>
                <div>
                  <label className="label" htmlFor="pw-confirm">Confirm new password</label>
                  <input id="pw-confirm" type="password" autoComplete="new-password" className="input" value={pwForm.confirmPassword} onChange={(e) => setPwForm((f) => ({ ...f, confirmPassword: e.target.value }))} />
                </div>
              </div>
              <div className="flex justify-end">
                <button type="submit" className="btn-secondary" disabled={pwBusy}>
                  {pwBusy ? <Spinner className="h-4 w-4" /> : <LockKeyhole className="h-4 w-4" />} {pwBusy ? 'Updating…' : 'Update password'}
                </button>
              </div>
            </form>
          </div>

          {/* Right column */}
          <div className="space-y-5">
            <section className="card p-6">
              <h2 className="section-title flex items-center gap-2"><Palette className="h-4 w-4 text-violet-500" /> Appearance</h2>
              <div className="mt-4">
                <Toggle
                  checked={theme === 'dark'}
                  onChange={toggleTheme}
                  label="Dark mode"
                  description="Light theme is the default. Your preference is stored in this browser."
                />
              </div>
              <div className={`mt-4 flex items-center gap-3 rounded-xl border p-3.5 text-sm ${theme === 'dark' ? 'border-slate-700 bg-slate-950 text-slate-200' : 'border-slate-200 bg-slate-50 text-slate-700'}`}>
                {theme === 'dark' ? <Moon className="h-4 w-4" /> : <Sun className="h-4 w-4" />}
                Currently using the {theme === 'dark' ? 'dark' : 'light'} theme.
              </div>
            </section>

            <section className="card p-6">
              <h2 className="section-title flex items-center gap-2"><Server className="h-4 w-4 text-sky-500" /> Runtime integrations</h2>
              <p className="muted mt-0.5">Live status reported by the backend — nothing here is hard-coded in the browser.</p>
              <ul className="mt-4 space-y-3 text-sm">
                <li className="flex items-start justify-between gap-3">
                  <span className="flex items-center gap-2 text-slate-600 dark:text-slate-400"><Bot className="h-4 w-4 text-brand-500" /> AI provider</span>
                  <span className={`chip shrink-0 ${aiLive ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300' : 'bg-amber-50 text-amber-800 dark:bg-amber-500/10 dark:text-amber-300'}`}>
                    {aiLive ? <><CheckCircle2 className="h-3 w-3" /> Live</> : 'Demo engine'}
                  </span>
                </li>
                {aiLive && (
                  <li className="rounded-lg bg-slate-50 px-3 py-2 text-xs text-slate-500 dark:bg-slate-800/60 dark:text-slate-400">
                    {status?.aiProvider} · {status?.aiModel}
                  </li>
                )}
                <li className="flex items-start justify-between gap-3">
                  <span className="flex items-center gap-2 text-slate-600 dark:text-slate-400"><Terminal className="h-4 w-4 text-emerald-500" /> Judge0 code execution</span>
                  <span className={`chip shrink-0 ${judge0Configured ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300' : 'bg-amber-50 text-amber-800 dark:bg-amber-500/10 dark:text-amber-300'}`}>
                    {judge0Configured ? <><CheckCircle2 className="h-3 w-3" /> Configured</> : 'Static only'}
                  </span>
                </li>
                <li className="flex items-center justify-between gap-3">
                  <span className="flex items-center gap-2 text-slate-600 dark:text-slate-400"><Activity className="h-4 w-4 text-violet-500" /> Platform version</span>
                  <span className="text-xs font-medium text-slate-700 dark:text-slate-300">{status?.name} v{status?.version}</span>
                </li>
              </ul>
              {status?.notice && (
                <p className="mt-4 rounded-xl bg-amber-50 px-3.5 py-3 text-xs leading-relaxed text-amber-900 dark:bg-amber-500/10 dark:text-amber-200">{status.notice}</p>
              )}
              <p className="mt-3 text-[11px] leading-relaxed text-slate-400">
                Provider API keys live only in backend environment variables. The frontend never receives or stores AI or Judge0 credentials.
              </p>
            </section>

            <section className="card p-6">
              <h2 className="section-title flex items-center gap-2"><ShieldCheck className="h-4 w-4 text-emerald-500" /> Account & security</h2>
              <ul className="mt-3 space-y-2 text-sm text-slate-600 dark:text-slate-400">
                <li className="flex gap-2"><CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-500" /> JWT bearer authentication with BCrypt password hashing.</li>
                <li className="flex gap-2"><CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-500" /> Role-based access: students cannot reach administrator endpoints.</li>
                <li className="flex gap-2"><CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-500" /> Server-side rate limiting protects AI, execution and auth endpoints.</li>
                <li className="flex gap-2"><CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-500" /> Disabled accounts are rejected immediately, even with an existing token.</li>
              </ul>
            </section>
          </div>
        </div>
      )}
    </div>
  );
}
