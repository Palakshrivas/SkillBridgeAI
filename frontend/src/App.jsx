import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { Link } from 'react-router-dom';
import { Activity, ArrowLeft } from 'lucide-react';
import { useAuth } from './context/AuthContext.jsx';
import ProtectedRoute from './components/ProtectedRoute.jsx';
import Layout from './components/Layout.jsx';

import LoginPage from './pages/auth/LoginPage.jsx';
import RegisterPage from './pages/auth/RegisterPage.jsx';
import ForgotPasswordPage from './pages/auth/ForgotPasswordPage.jsx';
import ResetPasswordPage from './pages/auth/ResetPasswordPage.jsx';
import OnboardingPage from './pages/OnboardingPage.jsx';
import DashboardPage from './pages/DashboardPage.jsx';
import SkillAssessmentPage from './pages/SkillAssessmentPage.jsx';
import SkillGapPage from './pages/SkillGapPage.jsx';
import RoadmapPage from './pages/RoadmapPage.jsx';
import CodingLabPage from './pages/CodingLabPage.jsx';
import MentorPage from './pages/MentorPage.jsx';
import ProjectEnginePage from './pages/ProjectEnginePage.jsx';
import SimulatorPage from './pages/SimulatorPage.jsx';
import CodeReviewPage from './pages/CodeReviewPage.jsx';
import PortfolioPage from './pages/PortfolioPage.jsx';
import ReportsPage from './pages/ReportsPage.jsx';
import SettingsPage from './pages/SettingsPage.jsx';
import AdminPage from './pages/AdminPage.jsx';
import PublicPortfolioPage from './pages/PublicPortfolioPage.jsx';

function homeFor(user) {
  if (!user) return '/login';
  if (user.roles?.includes('ADMIN')) return '/admin';
  if (!user.onboardingCompleted) return '/onboarding';
  return '/';
}

function PublicOnly({ children }) {
  const { user, loading } = useAuth();
  if (!loading && user) return <Navigate to={homeFor(user)} replace />;
  return children;
}

function StudentOnly({ children }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (user.roles?.includes('ADMIN')) return <Navigate to="/admin" replace />;
  if (!user.onboardingCompleted) return <Navigate to="/onboarding" replace />;
  return children;
}

function AdminOnly({ children }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (!user.roles?.includes('ADMIN')) return <Navigate to="/" replace />;
  return children;
}

function OnboardingGate({ children }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (user.roles?.includes('ADMIN')) return <Navigate to="/admin" replace />;
  if (user.onboardingCompleted) return <Navigate to="/" replace />;
  return children;
}

function NotFoundPage() {
  const { user } = useAuth();
  const location = useLocation();
  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-slate-50 px-4 text-center dark:bg-slate-950">
      <span className="flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-brand-500 to-violet-600 text-white shadow-glow">
        <Activity className="h-7 w-7" strokeWidth={2.5} />
      </span>
      <p className="mt-6 text-sm font-semibold uppercase tracking-wide text-brand-600 dark:text-brand-400">404</p>
      <h1 className="mt-1 text-2xl font-bold tracking-tight text-slate-900 dark:text-white">Page not found</h1>
      <p className="mt-2 max-w-md text-sm text-slate-500 dark:text-slate-400">
        <code className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-xs dark:bg-slate-800">{location.pathname}</code> does not exist on SkillBridge AI.
      </p>
      <Link to={homeFor(user)} className="btn-primary mt-6">
        <ArrowLeft className="h-4 w-4" /> {user ? 'Back to dashboard' : 'Go to sign in'}
      </Link>
    </div>
  );
}

export default function App() {
  return (
    <Routes>
      {/* Public auth pages */}
      <Route path="/login" element={<PublicOnly><LoginPage /></PublicOnly>} />
      <Route path="/register" element={<PublicOnly><RegisterPage /></PublicOnly>} />
      <Route path="/forgot-password" element={<PublicOnly><ForgotPasswordPage /></PublicOnly>} />
      <Route path="/reset-password" element={<ResetPasswordPage />} />

      {/* Public shareable portfolio */}
      <Route path="/portfolio/:slug" element={<PublicPortfolioPage />} />

      {/* Onboarding */}
      <Route
        path="/onboarding"
        element={
          <ProtectedRoute>
            <OnboardingGate>
              <OnboardingPage />
            </OnboardingGate>
          </ProtectedRoute>
        }
      />

      {/* Authenticated app shell */}
      <Route
        element={
          <ProtectedRoute>
            <Layout />
          </ProtectedRoute>
        }
      >
        <Route path="/" element={<StudentOnly><DashboardPage /></StudentOnly>} />
        <Route path="/assessment" element={<StudentOnly><SkillAssessmentPage /></StudentOnly>} />
        <Route path="/skill-gap" element={<StudentOnly><SkillGapPage /></StudentOnly>} />
        <Route path="/roadmap" element={<StudentOnly><RoadmapPage /></StudentOnly>} />
        <Route path="/coding-lab" element={<StudentOnly><CodingLabPage /></StudentOnly>} />
        <Route path="/mentor" element={<StudentOnly><MentorPage /></StudentOnly>} />
        <Route path="/project-engine" element={<StudentOnly><ProjectEnginePage /></StudentOnly>} />
        <Route path="/simulator" element={<StudentOnly><SimulatorPage /></StudentOnly>} />
        <Route path="/code-review" element={<StudentOnly><CodeReviewPage /></StudentOnly>} />
        <Route path="/portfolio" element={<StudentOnly><PortfolioPage /></StudentOnly>} />
        <Route path="/reports" element={<StudentOnly><ReportsPage /></StudentOnly>} />
        <Route path="/settings" element={<SettingsPage />} />
        <Route path="/admin" element={<AdminOnly><AdminPage /></AdminOnly>} />
      </Route>

      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}
