import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import api from '../lib/api.js';

const PlatformContext = createContext(null);

/**
 * Loads /api/platform/status once (public endpoint) so every page can show honest
 * DEMO MODE banners driven by the backend — never hard-coded "AI is live" claims.
 */
export function PlatformProvider({ children }) {
  const [status, setStatus] = useState(null);
  const [loading, setLoading] = useState(true);

  const refresh = useCallback(async () => {
    try {
      const { data } = await api.get('/platform/status');
      setStatus(data);
      return data;
    } catch {
      setStatus(null);
      return null;
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refresh();
  }, [refresh]);

  const value = useMemo(
    () => ({
      status,
      loading,
      refresh,
      aiLive: Boolean(status?.aiLive),
      judge0Configured: Boolean(status?.judge0Configured),
      aiMode: status?.aiMode || 'DEMO',
      executionMode: status?.executionMode || 'STATIC_ONLY',
    }),
    [status, loading, refresh],
  );

  return <PlatformContext.Provider value={value}>{children}</PlatformContext.Provider>;
}

export function usePlatform() {
  const ctx = useContext(PlatformContext);
  if (!ctx) throw new Error('usePlatform must be used inside PlatformProvider');
  return ctx;
}
