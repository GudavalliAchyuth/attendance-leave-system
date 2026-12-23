import {
  createContext,
  useContext,
  useEffect,
  useState,
  useCallback,
} from 'react';

import authService from '@/services/authService';
import tokenManager from '@/auth/tokenManager';

const AuthContext = createContext(null);

const PROFILE_KEY = 'attendance.user';

function readCachedUser() {
  try {
    return JSON.parse(sessionStorage.getItem(PROFILE_KEY));
  } catch {
    return null;
  }
}

function cacheUser(user) {
  try {
    if (user) {
      sessionStorage.setItem(
        PROFILE_KEY,
        JSON.stringify({
          id: user.id,
          fullName: user.fullName,
          role: user.role,
          learnerId: user.learnerId,
          trainerId: user.trainerId,
        })
      );
    } else {
      sessionStorage.removeItem(PROFILE_KEY);
    }
  } catch {
    // Authentication must not depend on browser storage.
  }
}

function readTokenClaims(token) {
  const payload = token.split('.')[1];

  const normalized = payload
    .replace(/-/g, '+')
    .replace(/_/g, '/');

  const bytes = Uint8Array.from(
    atob(normalized),
    (character) => character.charCodeAt(0)
  );

  return JSON.parse(new TextDecoder().decode(bytes));
}

function restoreUserFromToken() {
  const token = tokenManager.getToken();

  if (!token) {
    return null;
  }

  const claims = readTokenClaims(token);

  const role = claims.role;

  if (!['ADMIN', 'TRAINER', 'LEARNER'].includes(role)) {
    throw new Error('Invalid user role');
  }

  const cached = readCachedUser();

  const sameUser =
    cached &&
    String(cached.id) === String(claims.sub) &&
    cached.role === role;

  return {
    id: Number(claims.sub),
    role,
    fullName: sameUser ? cached.fullName : role,
    learnerId: sameUser ? cached.learnerId : null,
    trainerId: sameUser ? cached.trainerId : null,
  };
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [initializing, setInitializing] = useState(true);
  const [authenticated, setAuthenticated] = useState(false);

  const clearUser = useCallback(() => {
    setUser(null);
    setAuthenticated(false);
    cacheUser(null);
  }, []);

  useEffect(() => {
    let mounted = true;

    const unsubscribe = tokenManager.subscribe(() => {
      if (!tokenManager.getToken()) {
        clearUser();
      }
    });

    async function initializeSession() {
      try {
        await authService.refreshSession();

        if (!mounted) return;

        const restoredUser = restoreUserFromToken();

        setUser(restoredUser);
        setAuthenticated(Boolean(restoredUser));
      } catch {
        if (mounted) {
          authService.clearSession();
          clearUser();
        }
      } finally {
        if (mounted) {
          setInitializing(false);
        }
      }
    }

    initializeSession();

    return () => {
      mounted = false;
      unsubscribe();
    };
  }, [clearUser]);

  const login = useCallback(async (identifier, password, setup) => {
    const loggedInUser = await authService.login(
      identifier,
      password,
      setup
    );

    cacheUser(loggedInUser);
    setUser(loggedInUser);
    setAuthenticated(true);

    return loggedInUser;
  }, []);

  const logout = useCallback(async () => {
    try {
      await authService.logout();
    } finally {
      clearUser();
    }
  }, [clearUser]);

  // Synchronize personal information after a profile update.
  const updateUserProfile = useCallback((profile) => {
    if (!profile || !user || !authenticated) {
      return;
    }

    if (!tokenManager.getToken()) {
      return;
    }

    if (
      String(profile.id) !== String(user.id) ||
      profile.role !== user.role
    ) {
      return;
    }

    const updatedUser = {
      ...user,
      fullName: profile.fullName ?? user.fullName,
      username: profile.username ?? user.username,
      email: profile.email ?? user.email,
      phone: profile.phone,
      active: profile.active,
      lastLoginAt: profile.lastLoginAt,
    };

    cacheUser(updatedUser);
    setUser(updatedUser);
  }, [user, authenticated]);

  const hasRole = (...roles) => {
    return authenticated && roles.includes(user?.role);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        authenticated,
        initializing,
        login,
        logout,
        hasRole,
        updateUserProfile,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const context = useContext(AuthContext);

  if (!context) {
    throw new Error(
      'useAuth must be used inside AuthProvider'
    );
  }

  return context;
}

export default AuthContext;