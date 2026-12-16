import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';
import { PageLoader } from './ui.jsx';

/**
 * Requires a valid session.
 *  - requireAdmin: only ADMIN accounts may enter.
 *  - requireOnboarded: student accounts must complete onboarding first (admins have no student profile
 *    and are sent to the admin dashboard instead).
 */
export default function ProtectedRoute({ children, requireOnboarded = false, requireAdmin = false, allowWithoutOnboarding = false }) {
  const { user, loading, isAdmin } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50 dark:bg-slate-950">
        <PageLoader label="Checking your session…" />
      </div>
    );
  }
  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  if (requireAdmin && !isAdmin) {
    return <Navigate to="/" replace />;
  }
  if (requireOnboarded && !allowWithoutOnboarding && !user.onboardingCompleted) {
    return <Navigate to={isAdmin ? '/admin' : '/onboarding'} replace />;
  }
  return children;
}
