import React, { useState, useEffect } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Package,
  Boxes,
  Users,
  ShoppingCart,
  Warehouse,
  Truck,
  MapPin,
  CreditCard,
  Bell,
  Search,
  LogOut,
  ShieldCheck,
  ChevronRight,
  Menu,
  X,
  Radio,
  ExternalLink,
  Network,
} from 'lucide-react';
import { useAuth } from '@/context/AuthContext';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { telemetryBus, LiveTelemetryEvent } from '@/lib/telemetry';

interface NavGroup {
  label: string;
  items: {
    name: string;
    path: string;
    icon: React.ElementType;
    badge?: string;
  }[];
}

const NAVIGATION_GROUPS: NavGroup[] = [
  {
    label: 'Overview',
    items: [
      { name: 'Control Tower', path: '/', icon: LayoutDashboard },
    ],
  },
  {
    label: 'Catalog & Stock',
    items: [
      { name: 'Products', path: '/products', icon: Package },
      { name: 'Inventory Stock', path: '/inventory', icon: Boxes },
      { name: 'Warehouses & Zones', path: '/warehouse', icon: Warehouse },
    ],
  },
  {
    label: 'Commerce & CRM',
    items: [
      { name: 'Orders & Shipments', path: '/orders', icon: ShoppingCart, badge: 'Live' },
      { name: 'Customers', path: '/customers', icon: Users },
    ],
  },
  {
    label: 'Fulfillment & Fleet',
    items: [
      { name: 'Delivery & Fleet', path: '/delivery', icon: Truck },
      { name: 'Live Tracking', path: '/tracking', icon: MapPin },
    ],
  },
  {
    label: 'Finance & Alerts',
    items: [
      { name: 'Billing & Invoices', path: '/billing', icon: CreditCard },
      { name: 'Notifications', path: '/notifications', icon: Bell },
    ],
  },
  {
    label: 'Architecture & Tracing',
    items: [
      { name: 'Service Flow & Tracing', path: '/flow', icon: Network, badge: 'Live Trace' },
    ],
  },
];

export const AppLayout: React.FC = () => {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [quickTrackQuery, setQuickTrackQuery] = useState('');
  const [lastTelemetry, setLastTelemetry] = useState<LiveTelemetryEvent | null>(null);
  const [telemetryCount, setTelemetryCount] = useState<number>(0);
  const [showMiniLog, setShowMiniLog] = useState(false);
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    return telemetryBus.subscribe((evt) => {
      setLastTelemetry(evt);
      setTelemetryCount((prev) => prev + 1);
    });
  }, []);

  const handleQuickTrack = (e: React.FormEvent) => {
    e.preventDefault();
    if (!quickTrackQuery.trim()) return;
    const query = quickTrackQuery.trim();
    if (query.toUpperCase().startsWith('TRK-') || query.toUpperCase().startsWith('DEL-')) {
      navigate(`/tracking?query=${encodeURIComponent(query)}`);
    } else if (query.toUpperCase().startsWith('ORD-')) {
      navigate(`/orders?query=${encodeURIComponent(query)}`);
    } else {
      navigate(`/tracking?query=${encodeURIComponent(query)}`);
    }
    setQuickTrackQuery('');
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col antialiased text-slate-800">
      {/* Top Header Bar */}
      <header className="sticky top-0 z-40 bg-white border-b border-slate-200/80 shadow-xs h-16 flex items-center justify-between px-4 sm:px-6">
        <div className="flex items-center gap-4">
          <button
            onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
            className="lg:hidden p-2 text-slate-500 hover:text-slate-800 rounded-lg hover:bg-slate-100"
          >
            {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
          </button>

          {/* Brand Logo */}
          <NavLink to="/" className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-indigo-600 flex items-center justify-center text-white shadow-md shadow-indigo-600/30 font-black text-lg">
              LF
            </div>
            <div>
              <span className="font-bold text-base tracking-tight text-slate-900 block leading-tight">
                Logi<span className="text-indigo-600">Flow</span>
              </span>
              <span className="text-[10px] uppercase font-semibold text-slate-400 tracking-wider">
                Enterprise Logistics
              </span>
            </div>
          </NavLink>

          <div className="hidden md:flex items-center gap-1.5 ml-4 pl-4 border-l border-slate-200">
            <span className="relative flex h-2 w-2">
              <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-emerald-400 opacity-75"></span>
              <span className="relative inline-flex rounded-full h-2 w-2 bg-emerald-500"></span>
            </span>
            <span className="text-[11px] font-medium text-slate-500">API Gateway :8080 Active</span>
          </div>
        </div>

        {/* Global Quick Track & User Actions */}
        <div className="flex items-center gap-3">
          <form onSubmit={handleQuickTrack} className="relative hidden sm:block w-72">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
            <input
              type="text"
              placeholder="Quick Track (ORD-*, TRK-*)..."
              value={quickTrackQuery}
              onChange={(e) => setQuickTrackQuery(e.target.value)}
              className="w-full pl-9 pr-8 py-1.5 text-xs bg-slate-100/80 border border-slate-200 rounded-lg placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-indigo-500/20 focus:border-indigo-600 focus:bg-white transition-all font-mono"
            />
            {quickTrackQuery && (
              <button
                type="submit"
                className="absolute right-2 top-1/2 -translate-y-1/2 text-slate-400 hover:text-indigo-600"
              >
                <ChevronRight className="w-4 h-4" />
              </button>
            )}
          </form>

          {/* User Profile Info */}
          <div className="flex items-center gap-3 pl-3 border-l border-slate-200">
            <div className="text-right hidden sm:block">
              <div className="text-xs font-semibold text-slate-900 leading-tight">
                {user?.firstName ? `${user.firstName} ${user.lastName || ''}` : user?.username || 'Super Admin'}
              </div>
              <div className="flex items-center justify-end gap-1 mt-0.5">
                <ShieldCheck className="w-3 h-3 text-emerald-600" />
                <span className="text-[10px] font-medium text-slate-500 capitalize">
                  {user?.roles?.[0]?.replace('ROLE_', '') || 'Administrator'}
                </span>
              </div>
            </div>

            <div className="w-8 h-8 rounded-full bg-indigo-50 border border-indigo-200 flex items-center justify-center font-bold text-xs text-indigo-700">
              {user?.username ? user.username.charAt(0).toUpperCase() : 'A'}
            </div>

            <Button
              variant="ghost"
              size="icon"
              title="Sign Out"
              onClick={logout}
              className="text-slate-400 hover:text-rose-600 hover:bg-rose-50"
            >
              <LogOut className="w-4 h-4" />
            </Button>
          </div>
        </div>
      </header>

      {/* Main Container with Sidebar + Content */}
      <div className="flex-1 flex overflow-hidden">
        {/* Sidebar */}
        <aside
          className={`fixed inset-y-16 left-0 z-30 w-64 bg-white border-r border-slate-200/80 p-4 overflow-y-auto transform transition-transform duration-200 ease-in-out lg:static lg:translate-x-0 ${
            mobileMenuOpen ? 'translate-x-0' : '-translate-x-full'
          }`}
        >
          <div className="space-y-6">
            {NAVIGATION_GROUPS.map((group) => (
              <div key={group.label} className="space-y-1">
                <h3 className="px-3 text-[10px] font-bold uppercase tracking-wider text-slate-400">
                  {group.label}
                </h3>
                <div className="mt-1 space-y-0.5">
                  {group.items.map((item) => {
                    const Icon = item.icon;
                    return (
                      <NavLink
                        key={item.path}
                        to={item.path}
                        end={item.path === '/'}
                        onClick={() => setMobileMenuOpen(false)}
                        className={({ isActive }) =>
                          `group flex items-center justify-between px-3 py-2 rounded-lg text-xs font-medium transition-all ${
                            isActive
                              ? 'bg-indigo-50 text-indigo-700 font-semibold shadow-xs'
                              : 'text-slate-600 hover:bg-slate-50 hover:text-slate-900'
                          }`
                        }
                      >
                        {({ isActive }) => (
                          <>
                            <div className="flex items-center gap-2.5">
                              <Icon
                                className={`w-4 h-4 transition-colors ${
                                  isActive
                                    ? 'text-indigo-600'
                                    : 'text-slate-400 group-hover:text-slate-600'
                                }`}
                              />
                              <span>{item.name}</span>
                            </div>
                            {item.badge && (
                              <Badge variant="purple" size="sm" dot>
                                {item.badge}
                              </Badge>
                            )}
                          </>
                        )}
                      </NavLink>
                    );
                  })}
                </div>
              </div>
            ))}
          </div>

          {/* Microservices Cluster Footnote */}
          <div className="mt-8 pt-4 border-t border-slate-100 px-3">
            <div className="flex items-center justify-between text-[11px] text-slate-400">
              <span className="flex items-center gap-1.5">
                <Radio className="w-3.5 h-3.5 text-indigo-500" /> 9 Microservices
              </span>
              <a
                href="http://localhost:8080/actuator/health"
                target="_blank"
                rel="noreferrer"
                className="hover:text-indigo-600 inline-flex items-center gap-0.5"
              >
                Health <ExternalLink className="w-2.5 h-2.5" />
              </a>
            </div>
          </div>
        </aside>

        {/* Content Area */}
        <main className="flex-1 overflow-y-auto p-4 sm:p-6 lg:p-8 bg-slate-50">
          <Outlet />
        </main>
      </div>

      {/* Floating Real-Time Microservices Telemetry Dock */}
      <div className="fixed bottom-4 right-4 z-50 flex flex-col items-end gap-2 pointer-events-auto">
        {showMiniLog && (
          <div className="w-80 sm:w-96 bg-slate-900 text-white rounded-2xl shadow-2xl border border-slate-800 p-3 space-y-2 animate-in slide-in-from-bottom-2">
            <div className="flex items-center justify-between border-b border-slate-800 pb-2">
              <div className="flex items-center gap-2">
                <span className="w-2 h-2 rounded-full bg-emerald-400 animate-ping" />
                <span className="text-xs font-bold">Live Cluster Telemetry</span>
              </div>
              <div className="flex items-center gap-1">
                <NavLink
                  to="/flow"
                  onClick={() => setShowMiniLog(false)}
                  className="text-[10px] text-indigo-400 hover:text-indigo-300 font-bold px-1.5 py-0.5 rounded bg-indigo-950/60 border border-indigo-800 flex items-center gap-1"
                >
                  Full Flow Studio <ChevronRight className="w-3 h-3" />
                </NavLink>
                <button
                  type="button"
                  onClick={() => setShowMiniLog(false)}
                  className="text-slate-400 hover:text-white p-1 rounded hover:bg-slate-800"
                >
                  <X className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>

            <div className="max-h-48 overflow-y-auto divide-y divide-slate-800 text-[11px] font-mono">
              {telemetryBus.getHistory().slice(0, 5).map((evt) => (
                <div key={evt.id} className="py-1.5 flex items-center justify-between gap-2">
                  <div className="flex items-center gap-1.5 truncate">
                    <span
                      className={`text-[9px] font-bold px-1 py-0.2 rounded ${
                        evt.method === 'GET'
                          ? 'bg-blue-900 text-blue-300'
                          : evt.method === 'POST'
                          ? 'bg-emerald-900 text-emerald-300'
                          : 'bg-amber-900 text-amber-300'
                      }`}
                    >
                      {evt.method}
                    </span>
                    <span className="text-slate-300 truncate">{evt.url}</span>
                  </div>
                  <div className="flex items-center gap-1 shrink-0 text-[10px]">
                    <span className="text-emerald-400 font-bold">{evt.latencyMs}ms</span>
                  </div>
                </div>
              ))}
              {telemetryBus.getHistory().length === 0 && (
                <div className="py-4 text-center text-slate-500 text-[11px]">
                  Perform any action to see live telemetry traffic!
                </div>
              )}
            </div>
          </div>
        )}

        <button
          type="button"
          onClick={() => setShowMiniLog(!showMiniLog)}
          className="flex items-center gap-2.5 px-3 py-2 rounded-full bg-slate-900 text-white shadow-xl border border-slate-700/80 hover:border-indigo-500 hover:bg-slate-800 transition-all cursor-pointer group text-xs font-semibold"
          title="Click to view real-time microservices traffic"
        >
          <span className="flex h-2.5 w-2.5 relative">
            <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-emerald-400 opacity-75"></span>
            <span className="relative inline-flex rounded-full h-2.5 w-2.5 bg-emerald-500"></span>
          </span>
          <span className="font-mono text-[11px] text-slate-300">
            {lastTelemetry ? (
              <>
                <strong className="text-emerald-400">{lastTelemetry.method}</strong>{' '}
                <span className="text-slate-400 truncate max-w-[140px] inline-block align-bottom">{lastTelemetry.url}</span>{' '}
                <span className="text-indigo-400">({lastTelemetry.latencyMs}ms)</span>
              </>
            ) : (
              'Live Cluster Traffic'
            )}
          </span>
          {telemetryCount > 0 && (
            <span className="bg-indigo-600 text-white text-[10px] font-bold px-1.5 py-0.2 rounded-full tabular-nums">
              {telemetryCount}
            </span>
          )}
        </button>
      </div>
    </div>
  );
};
