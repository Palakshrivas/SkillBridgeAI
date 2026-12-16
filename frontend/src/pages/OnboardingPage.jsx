import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Activity, ArrowRight, GraduationCap, LogOut, Sparkles } from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { useAuth } from '../context/AuthContext.jsx';
import { Alert, PageLoader, Spinner } from '../components/ui.jsx';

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

const GOAL_SUGGESTIONS = ['Java Full Stack Developer', 'Java Backend Developer', 'Frontend Developer (React)', 'Data Analyst', 'Software Engineer (DSA + Backend)'];

/** First-run profile setup. Onboarding completes once degree, college and career goal are provided. */
export default function OnboardingPage() {
  const { user, refreshUser, logout } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState(EMPTY);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let cancelled = false;
    api
      .get('/profile')
      .then(({ data }) => {
        if (cancelled) return;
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
      })
      .catch((err) => !cancelled && setError(errorMessage(err, 'Unable to load your profile.')))
      .finally(() => !cancelled && setLoading(false));
    return () => {
      cancelled = true;
    };
  }, []);

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    if (!form.degree.trim() || !form.college.trim() || !form.careerGoal.trim()) {
      setError('Please fill in at least your degree, college and career goal to finish onboarding.');
      return;
    }
    setBusy(true);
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
      await api.put('/profile', payload);
      await refreshUser();
      navigate('/', { replace: true });
    } catch (err) {
      setError(errorMessage(err, 'Unable to save your profile. Please check the fields and try again.'));
    } finally {
      setBusy(false);
    }
  };

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50 dark:bg-slate-950">
        <PageLoader label="Loading your profile…" />
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-slate-50 dark:bg-slate-950">
      <div className="mx-auto max-w-3xl px-4 py-8 sm:px-6 lg:py-12">
        <div className="mb-6 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-gradient-to-br from-brand-500 via-brand-600 to-violet-600 text-white shadow-glow">
              <Activity className="h-5 w-5" strokeWidth={2.5} />
            </span>
            <div className="leading-tight">
              <p className="text-[15px] font-bold tracking-tight text-slate-900 dark:text-white">
                SkillBridge <span className="text-brand-600 dark:text-brand-400">AI</span>
              </p>
              <p className="text-[11px] text-slate-500 dark:text-slate-400">Profile setup</p>
            </div>
          </div>
          <button type="button" onClick={handleLogout} className="btn-ghost text-xs">
            <LogOut className="h-4 w-4" /> Sign out
          </button>
        </div>

        <div className="card overflow-hidden">
          <div className="border-b border-slate-200 bg-gradient-to-r from-brand-50 via-white to-violet-50 px-6 py-6 dark:border-slate-800 dark:from-brand-500/10 dark:via-slate-900 dark:to-violet-500/10 sm:px-8">
            <p className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-brand-600 dark:text-brand-300">
              <Sparkles className="h-3.5 w-3.5" /> Welcome{user?.fullName ? `, ${user.fullName.split(' ')[0]}` : ''}
            </p>
            <h1 className="mt-1.5 text-2xl font-bold tracking-tight text-slate-900 dark:text-white">Tell us about your academic journey</h1>
            <p className="mt-1.5 max-w-xl text-sm text-slate-600 dark:text-slate-400">
              This context personalises your project blueprints, mentor explanations and career readiness view. It does not create any scores —
              scores only come from activities you complete.
            </p>
          </div>

          <form onSubmit={submit} className="space-y-6 px-6 py-6 sm:px-8">
            {error && <Alert tone="error">{error}</Alert>}

            <div>
              <h2 className="mb-3 flex items-center gap-2 text-sm font-semibold text-slate-900 dark:text-white">
                <GraduationCap className="h-4 w-4 text-brand-500" /> Academic details
              </h2>
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="label" htmlFor="ob-name">Full name</label>
                  <input id="ob-name" className="input" value={form.fullName} onChange={set('fullName')} required maxLength={120} />
                </div>
                <div>
                  <label className="label" htmlFor="ob-email">Email</label>
                  <input id="ob-email" type="email" className="input" value={form.email} onChange={set('email')} required />
                </div>
                <div>
                  <label className="label" htmlFor="ob-degree">Degree *</label>
                  <input id="ob-degree" className="input" placeholder="e.g. B.Tech" value={form.degree} onChange={set('degree')} required maxLength={120} />
                </div>
                <div>
                  <label className="label" htmlFor="ob-branch">Branch / specialisation</label>
                  <input id="ob-branch" className="input" placeholder="e.g. CSE" value={form.branch} onChange={set('branch')} maxLength={80} />
                </div>
                <div className="sm:col-span-2">
                  <label className="label" htmlFor="ob-college">College / university *</label>
                  <input id="ob-college" className="input" placeholder="e.g. Your Institute of Technology" value={form.college} onChange={set('college')} required maxLength={160} />
                </div>
                <div>
                  <label className="label" htmlFor="ob-semester">Current semester</label>
                  <input id="ob-semester" type="number" min="1" max="12" className="input" placeholder="e.g. 6" value={form.semester} onChange={set('semester')} />
                </div>
                <div>
                  <label className="label" htmlFor="ob-cgpa">CGPA (optional)</label>
                  <input id="ob-cgpa" type="number" min="0" max="10" step="0.01" className="input" placeholder="e.g. 8.2" value={form.cgpa} onChange={set('cgpa')} />
                </div>
              </div>
            </div>

            <div>
              <h2 className="mb-3 text-sm font-semibold text-slate-900 dark:text-white">Skills & career goal</h2>
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="label" htmlFor="ob-langs">Programming languages</label>
                  <input id="ob-langs" className="input" placeholder="Java, SQL, JavaScript (comma separated)" value={form.programmingLanguages} onChange={set('programmingLanguages')} />
                </div>
                <div>
                  <label className="label" htmlFor="ob-skills">Technical skills</label>
                  <input id="ob-skills" className="input" placeholder="Java, DSA, SQL, React (comma separated)" value={form.technicalSkills} onChange={set('technicalSkills')} />
                </div>
                <div className="sm:col-span-2">
                  <label className="label" htmlFor="ob-goal">Career goal *</label>
                  <input id="ob-goal" className="input" placeholder="e.g. Java Full Stack Developer" value={form.careerGoal} onChange={set('careerGoal')} required maxLength={255} />
                  <div className="mt-2 flex flex-wrap gap-1.5">
                    {GOAL_SUGGESTIONS.map((g) => (
                      <button
                        key={g}
                        type="button"
                        onClick={() => setForm((f) => ({ ...f, careerGoal: g }))}
                        className={`chip border transition ${form.careerGoal === g ? 'border-brand-300 bg-brand-50 text-brand-700 dark:border-brand-500/40 dark:bg-brand-500/15 dark:text-brand-200' : 'border-slate-200 bg-white text-slate-600 hover:border-brand-200 hover:text-brand-700 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300'}`}
                      >
                        {g}
                      </button>
                    ))}
                  </div>
                </div>
                <div className="sm:col-span-2">
                  <label className="label" htmlFor="ob-projects">Previous projects (optional)</label>
                  <textarea id="ob-projects" rows={3} maxLength={4000} className="input resize-y" placeholder="Briefly describe any academic or personal projects you have built." value={form.previousProjects} onChange={set('previousProjects')} />
                </div>
              </div>
            </div>

            <div className="flex flex-col-reverse items-center justify-between gap-3 border-t border-slate-200 pt-5 dark:border-slate-800 sm:flex-row">
              <p className="text-xs text-slate-500 dark:text-slate-400">* Degree, college and career goal are required to complete onboarding.</p>
              <button type="submit" className="btn-primary w-full sm:w-auto" disabled={busy}>
                {busy ? <Spinner className="h-4 w-4" /> : <ArrowRight className="h-4 w-4" />}
                {busy ? 'Saving…' : 'Complete setup'}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
}
