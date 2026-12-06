import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { authApi } from '../api/authApi';
import { TOKEN_STORAGE_KEY, USER_STORAGE_KEY } from '../api/axiosClient';

const AuthContext = createContext(null);

function isTokenExpired(token) {
  if (!token || typeof token !== 'string') return true;
  const parts = token.split('.');
  if (parts.length !== 3) return true;
  try {
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    const payload = JSON.parse(atob(base64));
    if (!payload.exp) return false;
    return Date.now() >= payload.exp * 1000;
  } catch {
    return true;
  }
}

function readStoredAuth() {
  const token = localStorage.getItem(TOKEN_STORAGE_KEY);
  const rawUser = localStorage.getItem(USER_STORAGE_KEY);
  if (!token || !rawUser || isTokenExpired(token)) {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    localStorage.removeItem(USER_STORAGE_KEY);
    return { token: null, user: null };
  }
  try {
    return { token, user: JSON.parse(rawUser) };
  } catch {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    localStorage.removeItem(USER_STORAGE_KEY);
    return { token: null, user: null };
  }
}

export function AuthProvider({ children }) {
  const initial = useMemo(() => readStoredAuth(), []);
  const [token, setToken] = useState(initial.token);
  const [user, setUser] = useState(initial.user);
  const [sessionNotice, setSessionNotice] = useState('');

  const clearSession = useCallback((notice = '') => {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    localStorage.removeItem(USER_STORAGE_KEY);
    setToken(null);
    setUser(null);
    if (notice) {
      setSessionNotice(notice);
    }
  }, []);

  useEffect(() => {
    const handleUnauthorized = () => {
      clearSession('Your session expired or is invalid. Please sign in again.');
    };
    window.addEventListener('bugtrack:unauthorized', handleUnauthorized);
    return () => window.removeEventListener('bugtrack:unauthorized', handleUnauthorized);
  }, [clearSession]);

  const persistAuth = useCallback((authResponse) => {
    const safeUser = authResponse.user
      ? {
          id: authResponse.user.id,
          fullName: authResponse.user.fullName,
          email: authResponse.user.email,
          role: authResponse.user.role,
          createdAt: authResponse.user.createdAt
        }
      : null;

    localStorage.setItem(TOKEN_STORAGE_KEY, authResponse.token);
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(safeUser));
    setToken(authResponse.token);
    setUser(safeUser);
    setSessionNotice('');
    return authResponse;
  }, []);

  const login = useCallback(
    async (credentials) => {
      const response = await authApi.login(credentials);
      return persistAuth(response);
    },
    [persistAuth]
  );

  const register = useCallback(
    async (payload) => {
      const response = await authApi.register(payload);
      return persistAuth(response);
    },
    [persistAuth]
  );

  const logout = useCallback(() => {
    clearSession('');
  }, [clearSession]);

  const value = useMemo(
    () => ({
      token,
      user,
      sessionNotice,
      clearSessionNotice: () => setSessionNotice(''),
      isAuthenticated: Boolean(token && user && !isTokenExpired(token)),
      isAdmin: user?.role === 'ADMIN',
      isTeamLead: user?.role === 'TEAM_LEAD',
      isDeveloper: user?.role === 'DEVELOPER',
      login,
      register,
      logout
    }),
    [token, user, sessionNotice, login, register, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return ctx;
}
