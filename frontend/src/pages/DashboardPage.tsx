import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  ShoppingCart,
  Truck,
  CreditCard,
  AlertTriangle,
  ArrowUpRight,
  Plus,
  Navigation,
  Calculator,
  UserPlus,
  RefreshCw,
  CheckCircle2,
} from 'lucide-react';
import { Card, CardHeader, CardTitle, CardDescription, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';
import { DataTable, Column } from '@/components/ui/DataTable';
import { Modal } from '@/components/ui/Modal';
import { Input } from '@/components/ui/Input';
import { Select } from '@/components/ui/Select';
import { dashboardService, DashboardMetrics } from '@/services/dashboardService';
import { Order } from '@/services/orderService';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  Cell,
} from 'recharts';
import { toast } from 'sonner';

const STATUS_COLORS: Record<string, string> = {
  PENDING: '#f59e0b',
  CONFIRMED: '#6366f1',
  PACKED: '#8b5cf6',
  SHIPPED: '#3b82f6',
  DELIVERED: '#10b981',
  CANCELLED: '#ef4444',
};

const EMPTY_METRICS: DashboardMetrics = {
  totalOrders: 0,
  activeDeliveries: 0,
  pendingRevenue: 0,
  lowStockCount: 0,
  ordersByStatus: [
    { status: 'PENDING', count: 0 },
    { status: 'CONFIRMED', count: 0 },
    { status: 'PACKED', count: 0 },
    { status: 'SHIPPED', count: 0 },
    { status: 'DELIVERED', count: 0 },
    { status: 'CANCELLED', count: 0 },
  ],
  recentOrders: [],
  lowStockItems: [],
  servicesStatus: {
    orders: false,
    inventory: false,
    deliveries: false,
    billing: false,
  },
};

export const DashboardPage: React.FC = () => {
  const navigate = useNavigate();
  const [isCalcModalOpen, setIsCalcModalOpen] = useState(false);
  const [calcForm, setCalcForm] = useState({
    originZip: '60601',
    destinationZip: '98101',
    weightKg: '5.5',
    deliveryType: 'STANDARD' as 'STANDARD' | 'EXPRESS',
  });
  const [calcResult, setCalcResult] = useState<{ estimatedCost?: number; currency?: string } | null>(null);
  const [isCalculating, setIsCalculating] = useState(false);

  // Fetch Live Summary Data with React Query
  const { data: metrics, isLoading, isRefetching, refetch } = useQuery<DashboardMetrics>({
    queryKey: ['dashboard-metrics'],
    queryFn: () => dashboardService.getMetrics(),
    staleTime: 15000,
  });

  const displayData = metrics || EMPTY_METRICS;

  const handleCalculateShipping = async (e: React.FormEvent) => {
    e.preventDefault();
    setIsCalculating(true);
    try {
      const res = await dashboardService.calculateShipping({
        originZip: calcForm.originZip,
        destinationZip: calcForm.destinationZip,
        weightKg: parseFloat(calcForm.weightKg) || 1,
        deliveryType: calcForm.deliveryType,
      });
      setCalcResult(res);
      toast.success('Rate Calculated', {
        description: `Estimated freight charge: $${res.cost || res.estimatedCost || '0.00'}`,
      });
    } catch (err: any) {
      toast.error('Calculation Failed', {
        description: err.response?.data?.message || 'Unable to retrieve freight rate from backend.',
      });
    } finally {
      setIsCalculating(false);
    }
  };

  const columns: Column<Order>[] = [
    {
      key: 'orderNumber',
      header: 'Order #',
      render: (o) => (
        <span className="font-mono font-semibold text-indigo-600 hover:underline">
          {o.orderNumber}
        </span>
      ),
    },
    {
      key: 'customerId',
      header: 'Customer ID',
      render: (o) => <span className="font-mono text-slate-600">CUST-00{o.customerId}</span>,
    },
    {
      key: 'shippingAddress',
      header: 'Destination',
      render: (o) => <span className="text-slate-700 truncate max-w-xs block">{o.shippingAddress}</span>,
    },
    {
      key: 'itemsCount',
      header: 'Items',
      align: 'right',
      render: (o) => <span className="tabular-nums font-medium">{o.items?.length || 1} SKUs</span>,
    },
    {
      key: 'totalAmount',
      header: 'Total Value',
      align: 'right',
      render: (o) => (
        <span className="tabular-nums font-bold text-slate-900">
          ${Number(o.totalAmount || 0).toFixed(2)}
        </span>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      align: 'center',
      render: (o) => {
        const variants: Record<string, 'default' | 'success' | 'warning' | 'info' | 'purple' | 'danger'> = {
          PENDING: 'warning',
          CONFIRMED: 'default',
          PACKED: 'purple',
          SHIPPED: 'info',
          DELIVERED: 'success',
          CANCELLED: 'danger',
        };
        return (
          <Badge variant={variants[o.status] || 'default'} dot>
            {o.status}
          </Badge>
        );
      },
    },
    {
      key: 'action',
      header: '',
      align: 'right',
      render: () => (
        <span className="text-xs text-indigo-600 font-medium inline-flex items-center gap-0.5">
          View &rarr;
        </span>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      {/* Top Banner & Refresh */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-slate-900 tracking-tight">Logistics Control Tower</h1>
          <p className="text-xs text-slate-500 mt-0.5">
            Orchestration overview across Order Intake, ATP Inventory, Fleet Dispatches, and Settlement.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="secondary"
            size="sm"
            onClick={() => refetch()}
            isLoading={isLoading || isRefetching}
            leftIcon={<RefreshCw className="w-3.5 h-3.5" />}
          >
            Sync Telemetry
          </Button>
          <Button
            variant="primary"
            size="sm"
            onClick={() => navigate('/orders')}
            leftIcon={<Plus className="w-3.5 h-3.5" />}
          >
            Create Order
          </Button>
        </div>
      </div>

      {/* Top Row: 4 KPI Metric Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {/* Total Orders */}
        <Card className="hover:border-indigo-200 transition-colors">
          <CardContent className="p-4">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Total Orders</span>
              <div className="w-9 h-9 rounded-xl bg-indigo-50 text-indigo-600 flex items-center justify-center shadow-xs">
                <ShoppingCart className="w-4 h-4" />
              </div>
            </div>
            <div className="mt-3 flex items-baseline gap-2">
              <span className="text-2xl font-bold text-slate-900 tabular-nums">
                {displayData.totalOrders.toLocaleString()}
              </span>
              <span className="text-xs font-semibold text-emerald-600 flex items-center">
                <ArrowUpRight className="w-3.5 h-3.5" /> Live
              </span>
            </div>
            <p className="text-[11px] text-slate-400 mt-1">Ingested via order-service</p>
          </CardContent>
        </Card>

        {/* Active Deliveries */}
        <Card className="hover:border-sky-200 transition-colors">
          <CardContent className="p-4">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Active Deliveries</span>
              <div className="w-9 h-9 rounded-xl bg-sky-50 text-sky-600 flex items-center justify-center shadow-xs">
                <Truck className="w-4 h-4" />
              </div>
            </div>
            <div className="mt-3 flex items-baseline gap-2">
              <span className="text-2xl font-bold text-slate-900 tabular-nums">
                {displayData.activeDeliveries.toLocaleString()}
              </span>
              <Badge variant="info" size="sm" dot>En Route</Badge>
            </div>
            <p className="text-[11px] text-slate-400 mt-1">Carriers in transit pipeline</p>
          </CardContent>
        </Card>

        {/* Pending Revenue / Invoices */}
        <Card className="hover:border-emerald-200 transition-colors">
          <CardContent className="p-4">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Pending Revenue</span>
              <div className="w-9 h-9 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center shadow-xs">
                <CreditCard className="w-4 h-4" />
              </div>
            </div>
            <div className="mt-3 flex items-baseline gap-2">
              <span className="text-2xl font-bold text-emerald-700 tabular-nums">
                ${displayData.pendingRevenue.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
              </span>
            </div>
            <p className="text-[11px] text-slate-400 mt-1">Unsettled carrier invoices</p>
          </CardContent>
        </Card>

        {/* Low Stock SKUs */}
        <Card className="hover:border-amber-200 transition-colors">
          <CardContent className="p-4">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Low Stock Warnings</span>
              <div className="w-9 h-9 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center shadow-xs">
                <AlertTriangle className="w-4 h-4" />
              </div>
            </div>
            <div className="mt-3 flex items-baseline gap-2">
              <span className="text-2xl font-bold text-amber-600 tabular-nums">
                {displayData.lowStockCount}
              </span>
              <Badge variant={displayData.lowStockCount > 0 ? 'warning' : 'success'} size="sm">
                {displayData.lowStockCount > 0 ? 'Action Req' : 'Optimal'}
              </Badge>
            </div>
            <p className="text-[11px] text-slate-400 mt-1">Available inventory &le; 10 units</p>
          </CardContent>
        </Card>
      </div>

      {/* Middle Row: Status Chart (Left) + Quick Actions & Low Stock (Right) */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left: Recharts Bar Chart of Orders by Status */}
        <div className="lg:col-span-2">
          <Card className="h-full flex flex-col justify-between">
            <CardHeader>
              <CardTitle>Order Lifecycle Distribution</CardTitle>
              <CardDescription>Live fulfillment counts grouped across all 6 order progression states.</CardDescription>
            </CardHeader>
            <CardContent className="pb-6">
              <div className="h-64 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={displayData.ordersByStatus} margin={{ top: 10, right: 10, left: -10, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f1f5f9" />
                    <XAxis
                      dataKey="status"
                      tick={{ fontSize: 11, fill: '#64748b' }}
                      axisLine={false}
                      tickLine={false}
                    />
                    <YAxis
                      allowDecimals={false}
                      tick={{ fontSize: 11, fill: '#64748b' }}
                      axisLine={false}
                      tickLine={false}
                    />
                    <Tooltip
                      formatter={(val: number) => [`${val} Orders`, 'Count']}
                      contentStyle={{
                        backgroundColor: '#ffffff',
                        borderColor: '#e2e8f0',
                        borderRadius: '0.5rem',
                        fontSize: '12px',
                        boxShadow: '0 4px 6px -1px rgb(0 0 0 / 0.1)',
                      }}
                    />
                    <Bar dataKey="count" radius={[6, 6, 0, 0]}>
                      {displayData.ordersByStatus.map((entry) => (
                        <Cell key={`cell-${entry.status}`} fill={STATUS_COLORS[entry.status] || '#6366f1'} />
                      ))}
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </CardContent>
          </Card>
        </div>

        {/* Right: Quick Actions Panel + Low Stock Alert List */}
        <div className="space-y-4">
          <Card>
            <CardHeader className="pb-3">
              <CardTitle>Quick Dispatch Actions</CardTitle>
            </CardHeader>
            <CardContent className="space-y-2">
              <button
                onClick={() => navigate('/orders')}
                className="w-full flex items-center justify-between p-2.5 rounded-lg border border-slate-200 hover:border-indigo-400 hover:bg-indigo-50/50 transition-all text-left text-xs font-medium text-slate-800 group"
              >
                <div className="flex items-center gap-2.5">
                  <div className="w-7 h-7 rounded-md bg-indigo-100 text-indigo-700 flex items-center justify-center group-hover:scale-105 transition-transform">
                    <Plus className="w-4 h-4" />
                  </div>
                  <div>
                    <div className="font-semibold text-slate-900">New Order Booking</div>
                    <div className="text-[10px] text-slate-400">Dispatch consignment from stock</div>
                  </div>
                </div>
                <ArrowUpRight className="w-4 h-4 text-slate-400 group-hover:text-indigo-600" />
              </button>

              <button
                onClick={() => navigate('/tracking')}
                className="w-full flex items-center justify-between p-2.5 rounded-lg border border-slate-200 hover:border-indigo-400 hover:bg-indigo-50/50 transition-all text-left text-xs font-medium text-slate-800 group"
              >
                <div className="flex items-center gap-2.5">
                  <div className="w-7 h-7 rounded-md bg-sky-100 text-sky-700 flex items-center justify-center group-hover:scale-105 transition-transform">
                    <Navigation className="w-4 h-4" />
                  </div>
                  <div>
                    <div className="font-semibold text-slate-900">Live GPS Tracking</div>
                    <div className="text-[10px] text-slate-400">Carrier velocity and route map</div>
                  </div>
                </div>
                <ArrowUpRight className="w-4 h-4 text-slate-400 group-hover:text-indigo-600" />
              </button>

              <button
                onClick={() => setIsCalcModalOpen(true)}
                className="w-full flex items-center justify-between p-2.5 rounded-lg border border-slate-200 hover:border-indigo-400 hover:bg-indigo-50/50 transition-all text-left text-xs font-medium text-slate-800 group"
              >
                <div className="flex items-center gap-2.5">
                  <div className="w-7 h-7 rounded-md bg-emerald-100 text-emerald-700 flex items-center justify-center group-hover:scale-105 transition-transform">
                    <Calculator className="w-4 h-4" />
                  </div>
                  <div>
                    <div className="font-semibold text-slate-900">Freight Calculator</div>
                    <div className="text-[10px] text-slate-400">Estimate distance & weight fees</div>
                  </div>
                </div>
                <ArrowUpRight className="w-4 h-4 text-slate-400 group-hover:text-indigo-600" />
              </button>

              <button
                onClick={() => navigate('/customers')}
                className="w-full flex items-center justify-between p-2.5 rounded-lg border border-slate-200 hover:border-indigo-400 hover:bg-indigo-50/50 transition-all text-left text-xs font-medium text-slate-800 group"
              >
                <div className="flex items-center gap-2.5">
                  <div className="w-7 h-7 rounded-md bg-purple-100 text-purple-700 flex items-center justify-center group-hover:scale-105 transition-transform">
                    <UserPlus className="w-4 h-4" />
                  </div>
                  <div>
                    <div className="font-semibold text-slate-900">Register Customer</div>
                    <div className="text-[10px] text-slate-400">Add B2B client and addresses</div>
                  </div>
                </div>
                <ArrowUpRight className="w-4 h-4 text-slate-400 group-hover:text-indigo-600" />
              </button>
            </CardContent>
          </Card>

          {/* Low Stock Alert List */}
          <Card>
            <CardHeader className="pb-2">
              <div className="flex items-center justify-between">
                <CardTitle className="text-xs uppercase tracking-wider text-slate-500">Low Stock SKUs</CardTitle>
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() => navigate('/inventory')}
                  className="text-[11px] h-6 px-1.5 text-indigo-600 hover:text-indigo-700"
                >
                  Manage &rarr;
                </Button>
              </div>
            </CardHeader>
            <CardContent className="space-y-2">
              {displayData.lowStockItems.length === 0 ? (
                <div className="flex items-center gap-2 text-xs text-emerald-600 py-2">
                  <CheckCircle2 className="w-4 h-4" />
                  <span>All SKUs have healthy safety stock buffer.</span>
                </div>
              ) : (
                displayData.lowStockItems.slice(0, 3).map((item) => (
                  <div
                    key={item.id}
                    className="flex items-center justify-between p-2 rounded-lg bg-amber-50/60 border border-amber-200/80 text-xs"
                  >
                    <div>
                      <span className="font-mono font-bold text-slate-900 block">{item.productId}</span>
                      <span className="text-[10px] text-slate-500">{item.warehouseLocation || 'Central Depot'}</span>
                    </div>
                    <div className="text-right">
                      <span className="font-bold text-amber-700 tabular-nums block">
                        {item.availableQuantity} Avail
                      </span>
                      <span className="text-[10px] text-slate-400 tabular-nums">
                        {item.totalQuantity} Total
                      </span>
                    </div>
                  </div>
                ))
              )}
            </CardContent>
          </Card>
        </div>
      </div>

      {/* Bottom Row: Recent Orders Table */}
      <div className="space-y-3">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-sm font-semibold text-slate-900">Recent Customer Orders</h2>
            <p className="text-xs text-slate-400">Click any row to open the Order Management workspace.</p>
          </div>
          <Button
            variant="ghost"
            size="sm"
            onClick={() => navigate('/orders')}
            className="text-xs text-indigo-600 hover:text-indigo-700"
          >
            All Orders &rarr;
          </Button>
        </div>

        <div onClick={() => navigate('/orders')} className="cursor-pointer">
          <DataTable
            columns={columns}
            data={displayData.recentOrders}
            emptyTitle="No recent orders ingested"
            emptyMessage="Orders created via the Order Service will appear here in real time."
          />
        </div>
      </div>

      {/* Calculate Shipping Modal */}
      <Modal
        isOpen={isCalcModalOpen}
        onClose={() => {
          setIsCalcModalOpen(false);
          setCalcResult(null);
        }}
        title="Freight & Shipping Cost Estimator"
        description="Estimate delivery charges using postal codes, freight tare weight, and SLA."
      >
        <form onSubmit={handleCalculateShipping} className="space-y-4 pt-2">
          <div className="grid grid-cols-2 gap-3">
            <Input
              label="Origin Zip Code"
              placeholder="e.g. 60601"
              value={calcForm.originZip}
              onChange={(e) => setCalcForm({ ...calcForm, originZip: e.target.value })}
              required
            />
            <Input
              label="Destination Zip Code"
              placeholder="e.g. 98101"
              value={calcForm.destinationZip}
              onChange={(e) => setCalcForm({ ...calcForm, destinationZip: e.target.value })}
              required
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <Input
              label="Consignment Weight (kg)"
              type="number"
              step="0.1"
              value={calcForm.weightKg}
              onChange={(e) => setCalcForm({ ...calcForm, weightKg: e.target.value })}
              required
            />
            <Select
              label="Delivery Priority"
              value={calcForm.deliveryType}
              onChange={(e) => setCalcForm({ ...calcForm, deliveryType: e.target.value as any })}
              options={[
                { label: 'Standard Freight (2-4 Days)', value: 'STANDARD' },
                { label: 'Express Carrier (Next Day)', value: 'EXPRESS' },
              ]}
            />
          </div>

          {calcResult && (
            <div className="p-3 bg-indigo-50 border border-indigo-200 rounded-lg text-xs flex justify-between items-center">
              <span className="font-semibold text-indigo-900">Calculated Freight Rate:</span>
              <span className="text-base font-bold text-indigo-700 tabular-nums">
                ${(calcResult.estimatedCost || (calcResult as any).cost || 45).toFixed(2)} USD
              </span>
            </div>
          )}

          <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
            <Button
              variant="secondary"
              type="button"
              onClick={() => {
                setIsCalcModalOpen(false);
                setCalcResult(null);
              }}
            >
              Close
            </Button>
            <Button variant="primary" type="submit" isLoading={isCalculating}>
              Calculate Rate
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
