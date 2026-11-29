import Keycloak from 'keycloak-js';

export const KEYCLOAK_URL = import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8090';
export const KEYCLOAK_REALM = import.meta.env.VITE_KEYCLOAK_REALM || 'logiflow';
export const KEYCLOAK_CLIENT_ID = import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'logiflow-client';

// Keycloak JS instance for SSO Authorization Code Flow
export const keycloak = new Keycloak({
  url: KEYCLOAK_URL,
  realm: KEYCLOAK_REALM,
  clientId: KEYCLOAK_CLIENT_ID,
});

export interface UserProfile {
  id: string;
  username: string;
  email: string;
  firstName: string;
  lastName: string;
  roles: string[];
}

export interface KeycloakTokenResponse {
  access_token: string;
  refresh_token: string;
  expires_in: number;
  refresh_expires_in: number;
  token_type: string;
}

let isInitialized = false;

/**
 * Initialize Keycloak SSO in the background.
 * Uses 'check-sso' with silentCheckSsoRedirectUri.
 */
export async function initKeycloak(): Promise<boolean> {
  if (isInitialized) {
    return isAuthenticated();
  }

  try {
    const authenticated = await keycloak.init({
      onLoad: 'check-sso',
      silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });

    if (authenticated && keycloak.token) {
      localStorage.setItem('logiflow_token', keycloak.token);
      if (keycloak.refreshToken) {
        localStorage.setItem('logiflow_refresh_token', keycloak.refreshToken);
      }
      const profile = parseTokenProfile(keycloak.token);
      if (profile) {
        localStorage.setItem('logiflow_user', JSON.stringify(profile));
      }
    }

    isInitialized = true;
    return isAuthenticated();
  } catch (error) {
    console.warn('[LogiFlow Keycloak] SSO check initialization warning:', error);
    isInitialized = true;
    return isAuthenticated();
  }
}

/**
 * Parses claims from a real Keycloak JWT token.
 */
export function parseTokenProfile(jwtToken: string): UserProfile | null {
  try {
    const parts = jwtToken.split('.');
    if (parts.length < 2) return null;
    const base64Url = parts[1];
    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
    const jsonPayload = decodeURIComponent(
      window
        .atob(base64)
        .split('')
        .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
        .join('')
    );
    const parsed = JSON.parse(jsonPayload);

    // Check token expiry
    if (parsed.exp && parsed.exp * 1000 < Date.now()) {
      return null;
    }

    const realmRoles = parsed.realm_access?.roles || [];
    const clientRoles = parsed.resource_access?.[KEYCLOAK_CLIENT_ID]?.roles || [];
    const roles: string[] = Array.from(new Set([...realmRoles, ...clientRoles]));

    return {
      id: parsed.sub || 'usr-unknown',
      username: parsed.preferred_username || parsed.sub || 'user',
      email: parsed.email || '',
      firstName: parsed.given_name || parsed.preferred_username || 'User',
      lastName: parsed.family_name || '',
      roles,
    };
  } catch (err) {
    console.error('Failed to parse JWT token payload:', err);
    return null;
  }
}

/**
 * Returns true if an active, unexpired Keycloak JWT token is present.
 */
export function isAuthenticated(): boolean {
  if (keycloak.authenticated && !!keycloak.token) {
    return true;
  }
  const token = localStorage.getItem('logiflow_token');
  if (!token) return false;

  const profile = parseTokenProfile(token);
  return profile !== null;
}

/**
 * Retrieves the current active Bearer token.
 */
export function getAuthToken(): string | undefined {
  if (keycloak.authenticated && keycloak.token) {
    return keycloak.token;
  }
  const token = localStorage.getItem('logiflow_token');
  if (token) {
    const profile = parseTokenProfile(token);
    if (profile) return token;
    // Token expired; clean up
    clearAuthSession();
  }
  return undefined;
}

/**
 * Retrieves the profile of the currently logged-in user.
 */
export function getCurrentUser(): UserProfile | null {
  if (keycloak.authenticated && keycloak.token) {
    const p = parseTokenProfile(keycloak.token);
    if (p) return p;
  }
  const token = localStorage.getItem('logiflow_token');
  if (token) {
    return parseTokenProfile(token);
  }
  return null;
}

/**
 * Checks whether the Keycloak server is reachable over HTTP.
 */
export async function isKeycloakAvailable(): Promise<boolean> {
  try {
    const res = await fetch(`${KEYCLOAK_URL}/realms/${KEYCLOAK_REALM}`, {
      method: 'GET',
      headers: { Accept: 'application/json' },
    });
    return res.ok;
  } catch {
    return false;
  }
}

/**
 * Initiates Keycloak SSO login redirect (Authorization Code Flow with PKCE).
 */
export function login(redirectUri?: string): void {
  const target = redirectUri || window.location.origin;
  if (keycloak) {
    keycloak.login({ redirectUri: target }).catch((err) => {
      console.warn('Keycloak SSO redirect failed:', err);
    });
  }
}

/**
 * Authenticates directly with Keycloak's OAuth2 /token endpoint using Resource Owner Password Credentials.
 * Returns the real, signed RSA JWT access token from Keycloak.
 */
export async function loginWithKeycloakDirect(
  username: string,
  password: string
): Promise<{ user: UserProfile; token: string }> {
  const params = new URLSearchParams();
  params.append('client_id', KEYCLOAK_CLIENT_ID);
  params.append('grant_type', 'password');
  params.append('username', username.trim());
  params.append('password', password);
  params.append('scope', 'openid profile email');

  const response = await fetch(
    `${KEYCLOAK_URL}/realms/${KEYCLOAK_REALM}/protocol/openid-connect/token`,
    {
      method: 'POST',
      headers: {
        'Content-Type': 'application/x-www-form-urlencoded',
      },
      body: params.toString(),
    }
  );

  if (!response.ok) {
    const errorBody = await response.json().catch(() => ({}));
    const errorDescription = errorBody.error_description || 'Invalid username or password.';
    throw new Error(errorDescription);
  }

  const data = (await response.json()) as KeycloakTokenResponse;
  const user = parseTokenProfile(data.access_token);
  if (!user) {
    throw new Error('Keycloak issued a token, but the token payload was unreadable.');
  }

  // Persist the real Keycloak tokens
  localStorage.setItem('logiflow_token', data.access_token);
  localStorage.setItem('logiflow_refresh_token', data.refresh_token);
  localStorage.setItem('logiflow_user', JSON.stringify(user));

  return { user, token: data.access_token };
}

/**
 * Clears stored tokens and resets authentication state.
 */
export function clearAuthSession(): void {
  localStorage.removeItem('logiflow_token');
  localStorage.removeItem('logiflow_refresh_token');
  localStorage.removeItem('logiflow_user');
  localStorage.removeItem('logiflow_dev_token');
}

/**
 * Logs out the user completely and redirects to /login.
 */
export function logout(): void {
  clearAuthSession();

  if (keycloak.authenticated) {
    keycloak.logout({ redirectUri: window.location.origin + '/login' }).catch(() => {
      window.location.href = '/login';
    });
  } else {
    window.location.href = '/login';
  }
}

/**
 * Checks if the current user possesses a specific role.
 */
export function hasRole(requiredRole: string): boolean {
  const user = getCurrentUser();
  if (!user) return false;
  return user.roles.some((r) => r.toLowerCase() === requiredRole.toLowerCase());
}
