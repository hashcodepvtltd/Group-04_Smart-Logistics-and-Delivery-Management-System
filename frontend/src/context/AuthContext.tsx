import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import {
  UserProfile,
  initKeycloak,
  getCurrentUser,
  isAuthenticated as checkIsAuthenticated,
  login as keycloakLogin,
  loginWithKeycloakDirect,
  logout as keycloakLogout,
  clearAuthSession,
} from '@/lib/keycloak';

interface AuthContextType {
  user: UserProfile | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  loginWithCredentials: (username: string, password: string) => Promise<UserProfile>;
  loginWithKeycloakSso: (returnUrl?: string) => void;
  logout: () => void;
  refreshUser: () => void;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<UserProfile | null>(null);
  const [isAuthenticated, setIsAuthenticated] = useState<boolean>(false);
  const [isLoading, setIsLoading] = useState<boolean>(true);

  const refreshUser = useCallback(() => {
    const authenticated = checkIsAuthenticated();
    const currentUser = getCurrentUser();
    setIsAuthenticated(authenticated && currentUser !== null);
    setUser(currentUser);
  }, []);

  useEffect(() => {
    let isMounted = true;

    async function initializeAuth() {
      try {
        await initKeycloak();
        if (isMounted) {
          refreshUser();
        }
      } catch (err) {
        console.warn('Authentication initialization error:', err);
      } finally {
        if (isMounted) {
          setIsLoading(false);
        }
      }
    }

    initializeAuth();

    return () => {
      isMounted = false;
    };
  }, [refreshUser]);

  const loginWithCredentials = async (username: string, password: string): Promise<UserProfile> => {
    setIsLoading(true);
    try {
      const { user: authedUser } = await loginWithKeycloakDirect(username, password);
      setUser(authedUser);
      setIsAuthenticated(true);
      return authedUser;
    } finally {
      setIsLoading(false);
    }
  };

  const loginWithKeycloakSso = (returnUrl?: string) => {
    keycloakLogin(returnUrl);
  };

  const handleLogout = () => {
    clearAuthSession();
    setUser(null);
    setIsAuthenticated(false);
    keycloakLogout();
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated,
        isLoading,
        loginWithCredentials,
        loginWithKeycloakSso,
        logout: handleLogout,
        refreshUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = (): AuthContextType => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
