import React, { useState, useEffect } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import {
  ShieldCheck,
  Lock,
  User,
  KeyRound,
  ArrowRight,
  Server,
  Zap,
  CheckCircle2,
  AlertCircle,
  Truck,
  Users,
  Loader2,
} from 'lucide-react';
import { toast } from 'sonner';
import { isKeycloakAvailable } from '@/lib/keycloak';
import { useAuth } from '@/context/AuthContext';
import { Button } from '@/components/ui/Button';

export const LoginPage: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { isAuthenticated, isLoading: authLoading, loginWithCredentials, loginWithKeycloakSso } = useAuth();
  const from = (location.state as { from?: { pathname: string } })?.from?.pathname || '/';

  const [username, setUsername] = useState('admin');
  const [password, setPassword] = useState('admin123');
  const [submitting, setSubmitting] = useState(false);
  const [keycloakOnline, setKeycloakOnline] = useState<boolean | null>(null);

  // If already authenticated and not loading, redirect to intended page
  useEffect(() => {
    if (!authLoading && isAuthenticated) {
      navigate(from, { replace: true });
    }
  }, [authLoading, isAuthenticated, navigate, from]);

  // Check Keycloak availability
  useEffect(() => {
    let isMounted = true;
    isKeycloakAvailable().then((online) => {
      if (isMounted) {
        setKeycloakOnline(online);
      }
    });
    return () => {
      isMounted = false;
    };
  }, []);

  const handleKeycloakSso = () => {
    toast.info('Redirecting to Keycloak SSO...', {
      description: 'Authenticating with realm "logiflow" on port 8090.',
    });
    const returnUrl = window.location.origin + from;
    loginWithKeycloakSso(returnUrl);
  };

  const handleCredentialsLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!username.trim() || !password) {
      toast.error('Username and password required');
      return;
    }

    setSubmitting(true);
    try {
      const user = await loginWithCredentials(username.trim(), password);
      toast.success('Authenticated with Keycloak', {
        description: `Welcome back, ${user.firstName || user.username}! Roles: ${user.roles.join(', ')}`,
      });
      navigate(from, { replace: true });
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : 'Invalid username or password.';
      toast.error('Authentication Failed', {
        description: msg,
      });
    } finally {
      setSubmitting(false);
    }
  };

  const handleQuickRole = async (userPreset: string, passPreset: string, roleName: string) => {
    setUsername(userPreset);
    setPassword(passPreset);
    setSubmitting(true);
    try {
      await loginWithCredentials(userPreset, passPreset);
      toast.success(`Signed in as ${userPreset}`, {
        description: `Active role profile: ${roleName}`,
      });
      navigate(from, { replace: true });
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : 'Keycloak authentication error.';
      toast.error('Login Failed', {
        description: msg,
      });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col justify-center items-center p-4 sm:p-6 lg:p-8 antialiased text-slate-800">
      {/* Background ambient decorative shapes */}
      <div className="fixed inset-0 overflow-hidden pointer-events-none -z-10">
        <div className="absolute -top-40 -right-40 w-96 h-96 bg-indigo-200/40 rounded-full blur-3xl" />
        <div className="absolute -bottom-40 -left-40 w-96 h-96 bg-blue-200/40 rounded-full blur-3xl" />
      </div>

      <div className="w-full max-w-md">
        {/* Brand Header */}
        <div className="text-center mb-8">
          <div className="inline-flex items-center justify-center w-14 h-14 rounded-2xl bg-indigo-600 text-white shadow-xl shadow-indigo-600/30 mb-4 font-black text-2xl tracking-tighter">
            LF
          </div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Logi<span className="text-indigo-600">Flow</span> Control Tower
          </h1>
          <p className="text-xs text-slate-500 mt-1 font-medium">
            Smart Logistics, Fleet & Order Fulfillment Platform
          </p>
        </div>

        {/* Login Card */}
        <div className="bg-white rounded-2xl border border-slate-200 shadow-xl shadow-slate-200/50 p-6 sm:p-8 space-y-6">
          {/* SSO Section */}
          <div className="space-y-3">
            <div className="flex items-center justify-between text-xs font-semibold text-slate-700">
              <span>Enterprise Identity Provider</span>
              {keycloakOnline === true ? (
                <span className="inline-flex items-center gap-1 text-[11px] font-medium text-emerald-600 bg-emerald-50 px-2 py-0.5 rounded-full border border-emerald-200">
                  <CheckCircle2 className="w-3 h-3" /> Keycloak :8090
                </span>
              ) : keycloakOnline === false ? (
                <span className="inline-flex items-center gap-1 text-[11px] font-medium text-amber-600 bg-amber-50 px-2 py-0.5 rounded-full border border-amber-200">
                  <AlertCircle className="w-3 h-3" /> Offline
                </span>
              ) : (
                <span className="inline-flex items-center gap-1 text-[11px] font-medium text-slate-400 bg-slate-100 px-2 py-0.5 rounded-full">
                  Checking status...
                </span>
              )}
            </div>

            <Button
              type="button"
              onClick={handleKeycloakSso}
              disabled={submitting || authLoading}
              className="w-full bg-indigo-600 hover:bg-indigo-700 text-white py-2.5 text-xs font-semibold shadow-md shadow-indigo-600/20 flex items-center justify-center gap-2 group transition-all"
            >
              <KeyRound className="w-4 h-4 group-hover:rotate-45 transition-transform" />
              Sign In via Keycloak SSO
              <ArrowRight className="w-3.5 h-3.5 ml-auto text-indigo-200 group-hover:translate-x-0.5 transition-transform" />
            </Button>
            <p className="text-[11px] text-slate-400 text-center">
              Uses OAuth2 OpenID Connect realm <code className="font-mono text-slate-600">logiflow</code>
            </p>
          </div>

          {/* Divider */}
          <div className="relative flex items-center justify-center">
            <div className="border-t border-slate-200 w-full" />
            <span className="bg-white px-3 text-[11px] font-semibold uppercase tracking-wider text-slate-400 shrink-0">
              Or Real Keycloak Credentials
            </span>
            <div className="border-t border-slate-200 w-full" />
          </div>

          {/* Quick Real User Access */}
          <div className="space-y-2">
            <span className="text-[11px] font-medium text-slate-500 block">
              Quick Accounts in Keycloak Database:
            </span>
            <div className="grid grid-cols-3 gap-2 text-xs">
              <button
                type="button"
                disabled={submitting}
                onClick={() => handleQuickRole('admin', 'admin123', 'Administrator')}
                className="flex flex-col items-center p-2 rounded-lg border border-slate-200 bg-slate-50/50 hover:bg-indigo-50 hover:border-indigo-200 text-slate-700 hover:text-indigo-700 transition-all text-center font-medium disabled:opacity-50"
              >
                <ShieldCheck className="w-4 h-4 text-indigo-600 mb-1" />
                <div className="font-semibold text-[11px]">Admin</div>
                <div className="text-[9px] text-slate-400 font-mono">admin123</div>
              </button>

              <button
                type="button"
                disabled={submitting}
                onClick={() => handleQuickRole('dispatcher1', 'operator123', 'Dispatcher')}
                className="flex flex-col items-center p-2 rounded-lg border border-slate-200 bg-slate-50/50 hover:bg-indigo-50 hover:border-indigo-200 text-slate-700 hover:text-indigo-700 transition-all text-center font-medium disabled:opacity-50"
              >
                <Truck className="w-4 h-4 text-blue-600 mb-1" />
                <div className="font-semibold text-[11px]">Dispatcher</div>
                <div className="text-[9px] text-slate-400 font-mono">operator123</div>
              </button>

              <button
                type="button"
                disabled={submitting}
                onClick={() => handleQuickRole('customer1', 'customer123', 'Customer')}
                className="flex flex-col items-center p-2 rounded-lg border border-slate-200 bg-slate-50/50 hover:bg-indigo-50 hover:border-indigo-200 text-slate-700 hover:text-indigo-700 transition-all text-center font-medium disabled:opacity-50"
              >
                <Users className="w-4 h-4 text-emerald-600 mb-1" />
                <div className="font-semibold text-[11px]">Customer</div>
                <div className="text-[9px] text-slate-400 font-mono">customer123</div>
              </button>
            </div>
          </div>

          {/* Credentials Form */}
          <form onSubmit={handleCredentialsLogin} className="space-y-3 pt-2 border-t border-slate-100">
            <div>
              <label className="block text-[11px] font-semibold text-slate-600 mb-1">
                Username or Email
              </label>
              <div className="relative">
                <User className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
                <input
                  type="text"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  placeholder="admin, dispatcher1..."
                  className="w-full pl-9 pr-3 py-2 text-xs bg-slate-50 border border-slate-200 rounded-lg placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-indigo-500/20 focus:border-indigo-600 focus:bg-white transition-all font-mono"
                  required
                />
              </div>
            </div>

            <div>
              <label className="block text-[11px] font-semibold text-slate-600 mb-1">
                Password
              </label>
              <div className="relative">
                <Lock className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
                <input
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  className="w-full pl-9 pr-3 py-2 text-xs bg-slate-50 border border-slate-200 rounded-lg placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-indigo-500/20 focus:border-indigo-600 focus:bg-white transition-all font-mono"
                  required
                />
              </div>
            </div>

            <Button
              type="submit"
              variant="outline"
              disabled={submitting || authLoading}
              className="w-full py-2 text-xs font-semibold hover:bg-slate-100 text-slate-700 transition-all flex items-center justify-center gap-1.5"
            >
              {submitting ? (
                <>
                  <Loader2 className="w-3.5 h-3.5 animate-spin text-indigo-600" />
                  Authenticating with Keycloak...
                </>
              ) : (
                <>
                  <Zap className="w-3.5 h-3.5 text-indigo-600" />
                  Sign In with Credentials
                </>
              )}
            </Button>
          </form>
        </div>

        {/* Footer info */}
        <div className="text-center mt-6 text-[11px] text-slate-400 flex items-center justify-center gap-4">
          <span className="flex items-center gap-1">
            <Server className="w-3.5 h-3.5 text-slate-400" />
            Gateway :8080
          </span>
          <span>&bull;</span>
          <span>Keycloak :8090</span>
          <span>&bull;</span>
          <span>MySQL :3307</span>
        </div>
      </div>
    </div>
  );
};
