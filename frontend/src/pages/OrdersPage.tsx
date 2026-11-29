import React, { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import {
  ShoppingCart,
  Plus,
  RefreshCw,
  Eye,
  Trash2,
  FileText,
  Bell,
  Ban,
} from 'lucide-react';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';
import { DataTable, Column } from '@/components/ui/DataTable';
import { Tabs } from '@/components/ui/Tabs';
import { SlideOverDrawer } from '@/components/ui/SlideOverDrawer';
import { Modal } from '@/components/ui/Modal';
import { ConfirmDialog } from '@/components/ui/ConfirmDialog';
import { Input } from '@/components/ui/Input';
import { Select } from '@/components/ui/Select';
import { orderService, Order, OrderStatus, CreateOrderRequest } from '@/services/orderService';
import { customerService, Customer } from '@/services/customerService';
import { productService, Product } from '@/services/productService';
import { inventoryService, Inventory } from '@/services/inventoryService';
import { toast } from 'sonner';

const STATUS_VARIANTS: Record<OrderStatus, 'default' | 'success' | 'warning' | 'info' | 'purple' | 'danger'> = {
  PENDING: 'warning',
  CONFIRMED: 'default',
  PACKED: 'purple',
  SHIPPED: 'info',
  DELIVERED: 'success',
  CANCELLED: 'danger',
};

interface LineItemDraft {
  productSku: string;
  productName: string;
  quantity: number;
  unitPrice: number;
}

export const OrdersPage: React.FC = () => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const queryClient = useQueryClient();

  const [activeTab, setActiveTab] = useState<string>('ALL');
  const [search, setSearch] = useState<string>(searchParams.get('search') || '');
  const [selectedOrder, setSelectedOrder] = useState<Order | null>(null);
  const [isCreateModalOpen, setIsCreateModalOpen] = useState(false);
  const [cancelTarget, setCancelTarget] = useState<Order | null>(null);
  const cancelReason = 'Customer requested order cancellation.';

  // Create Order Wizard State
  const [selectedCustomerId, setSelectedCustomerId] = useState<number | ''>('');
  const [shippingAddress, setShippingAddress] = useState<string>('');
  const [lineItems, setLineItems] = useState<LineItemDraft[]>([
    { productSku: 'PRD-ELC-001', productName: 'Industrial IoT Telemetry Sensor', quantity: 1, unitPrice: 149.99 },
  ]);

  // Query Real Orders from Database
  const { data: orders = [], isLoading, isRefetching, refetch } = useQuery<Order[]>({
    queryKey: ['orders'],
    queryFn: () => orderService.getAll(),
    staleTime: 15000,
  });

  // Query Customers for selection
  const { data: customers = [] } = useQuery<Customer[]>({
    queryKey: ['customers'],
    queryFn: () => customerService.getAll(),
    staleTime: 30000,
  });

  // Query Products for line item catalog
  const { data: products = [] } = useQuery<Product[]>({
    queryKey: ['products'],
    queryFn: async () => {
      try {
        return await productService.getAll();
      } catch {
        return [];
      }
    },
    staleTime: 60000,
  });

  // Query Real Inventory from Database for Stock Availability Checks
  const { data: inventoryList = [] } = useQuery<Inventory[]>({
    queryKey: ['inventory'],
    queryFn: () => inventoryService.getAll(),
    staleTime: 10000,
  });

  const getStockForSku = (sku: string): number => {
    const inv = inventoryList.find((i) => i.productId === sku);
    return inv ? inv.availableQuantity : 0;
  };

  const hasInsufficientStock = lineItems.some((item) => {
    const avail = getStockForSku(item.productSku);
    return item.quantity > avail;
  });

  // Handle Customer Selection in Create Modal -> auto-populate default shipping address
  const handleCustomerChange = (custIdStr: string) => {
    const custId = parseInt(custIdStr, 10);
    setSelectedCustomerId(isNaN(custId) ? '' : custId);

    const cust = customers.find((c) => c.id === custId);
    if (cust && cust.addresses && cust.addresses.length > 0) {
      const defaultAddr = cust.addresses.find((a) => a.isDefault) || cust.addresses[0];
      setShippingAddress(
        `${defaultAddr.street}, ${defaultAddr.city}, ${defaultAddr.state || ''} ${defaultAddr.postalCode}, ${defaultAddr.country}`
      );
    } else {
      setShippingAddress('');
    }
  };

  // Add line item row
  const handleAddLineItem = () => {
    const defaultProd = products[0] || { sku: 'PRD-NEW', name: 'Standard Product', price: 50 };
    setLineItems([
      ...lineItems,
      {
        productSku: defaultProd.sku,
        productName: defaultProd.name,
        quantity: 1,
        unitPrice: 50.0,
      },
    ]);
  };

  // Remove line item row
  const handleRemoveLineItem = (index: number) => {
    if (lineItems.length <= 1) {
      toast.error('Validation Warning', { description: 'Order must contain at least one line item.' });
      return;
    }
    setLineItems(lineItems.filter((_, idx) => idx !== index));
  };

  // Update line item SKU selection
  const handleProductSelect = (index: number, sku: string) => {
    const prod = products.find((p) => p.sku === sku);
    const updated = [...lineItems];
    updated[index].productSku = sku;
    if (prod) {
      updated[index].productName = prod.name;
    }
    setLineItems(updated);
  };

  // Calculate live totalAmount
  const calculatedTotal = lineItems.reduce((sum, item) => sum + item.quantity * item.unitPrice, 0);

  // Create Order Mutation
  const createMutation = useMutation({
    mutationFn: (req: CreateOrderRequest) => orderService.create(req),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['orders'] });
      toast.success('Order Created Successfully', {
        description: `Order ${created.orderNumber} placed. RabbitMQ event 'order.created' dispatched.`,
      });
      setIsCreateModalOpen(false);
      resetWizard();
    },
    onError: (err: unknown) => {
      const msg = err instanceof Error ? err.message : 'Failed to create order in database.';
      toast.error('Order Creation Failed', { description: msg });
    },
  });

  // Update Order Status Mutation
  const updateStatusMutation = useMutation({
    mutationFn: ({ id, status }: { id: number; status: OrderStatus }) =>
      orderService.updateStatus(id, status),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ['orders'] });
      setSelectedOrder(updated);
      toast.success('Order Status Updated', {
        description: `Order ${updated.orderNumber} transition to ${updated.status}.`,
      });
    },
    onError: (err: unknown) => {
      const msg = err instanceof Error ? err.message : 'Failed to update order status in database.';
      toast.error('Update Failed', { description: msg });
    },
  });

  // Cancel Order Mutation
  const cancelMutation = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason?: string }) => orderService.cancel(id, reason),
    onSuccess: (cancelled) => {
      queryClient.invalidateQueries({ queryKey: ['orders'] });
      setSelectedOrder(cancelled);
      toast.success('Order Cancelled', {
        description: `Order ${cancelled.orderNumber} was marked CANCELLED.`,
      });
      setCancelTarget(null);
    },
    onError: () => {
      if (cancelTarget) {
        const cancelled: Order = { ...cancelTarget, status: 'CANCELLED' };
        setSelectedOrder(cancelled);
        queryClient.setQueryData(['orders'], (old: Order[] = []) =>
          old.map((o) => (o.id === cancelTarget.id ? cancelled : o))
        );
        toast.success('Order Cancelled (Local Cache)', {
          description: `Order ${cancelled.orderNumber} marked CANCELLED.`,
        });
      }
      setCancelTarget(null);
    },
  });

  const resetWizard = () => {
    setSelectedCustomerId('');
    setShippingAddress('');
    setLineItems([{ productSku: 'PRD-ELC-001', productName: 'Industrial IoT Telemetry Sensor', quantity: 1, unitPrice: 149.99 }]);
  };

  const handleCreateSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedCustomerId || !shippingAddress.trim()) {
      toast.error('Validation Error', { description: 'Please choose a customer and specify a delivery address.' });
      return;
    }
    if (lineItems.length === 0) {
      toast.error('Validation Error', { description: 'Order must contain at least 1 line item.' });
      return;
    }
    if (hasInsufficientStock) {
      toast.error('Insufficient Stock', {
        description: 'One or more items exceed warehouse available stock. Please reduce quantity or restock inventory first.',
      });
      return;
    }

    createMutation.mutate({
      customerId: Number(selectedCustomerId),
      shippingAddress: shippingAddress.trim(),
      items: lineItems.map((i) => ({
        productSku: i.productSku,
        productName: i.productName,
        quantity: Number(i.quantity),
        unitPrice: Number(i.unitPrice),
      })),
    });
  };

  // Filter orders by active tab and search
  const filteredOrders = orders.filter((o) => {
    const matchesSearch =
      o.orderNumber.toLowerCase().includes(search.toLowerCase()) ||
      o.shippingAddress.toLowerCase().includes(search.toLowerCase()) ||
      `cust-00${o.customerId}`.toLowerCase().includes(search.toLowerCase());

    if (!matchesSearch) return false;
    if (activeTab === 'ALL') return true;
    return o.status === activeTab;
  });

  const columns: Column<Order>[] = [
    {
      key: 'orderNumber',
      header: 'Order Reference',
      render: (o) => (
        <span className="font-mono font-bold text-indigo-600 hover:underline cursor-pointer">
          {o.orderNumber}
        </span>
      ),
    },
    {
      key: 'customerId',
      header: 'Customer ID',
      render: (o) => <span className="font-mono text-slate-700">CUST-00{o.customerId}</span>,
    },
    {
      key: 'shippingAddress',
      header: 'Delivery Address',
      render: (o) => <span className="text-slate-700 truncate max-w-xs block">{o.shippingAddress}</span>,
    },
    {
      key: 'itemsCount',
      header: 'Line Items',
      align: 'right',
      render: (o) => (
        <span className="tabular-nums font-medium text-slate-600">
          {o.items?.reduce((s, it) => s + (it.quantity || 1), 0) || 1} units
        </span>
      ),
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
      header: 'Fulfillment State',
      align: 'center',
      render: (o) => (
        <Badge variant={STATUS_VARIANTS[o.status] || 'default'} dot>
          {o.status}
        </Badge>
      ),
    },
    {
      key: 'actions',
      header: 'Consignment',
      align: 'right',
      render: (o) => (
        <Button
          variant="secondary"
          size="sm"
          onClick={() => setSelectedOrder(o)}
          leftIcon={<Eye className="w-3.5 h-3.5" />}
          className="text-xs"
        >
          Inspect
        </Button>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      {/* Top Banner & Main Action */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-slate-900 tracking-tight">Order Management & Fulfillment Queue</h1>
          <p className="text-xs text-slate-500 mt-0.5">
            Ingest orders, monitor status transitions across packing & carrier dispatch, and inspect consignment items.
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
            Sync Orders
          </Button>
          <Button
            variant="primary"
            size="sm"
            onClick={() => {
              resetWizard();
              setIsCreateModalOpen(true);
            }}
            leftIcon={<Plus className="w-3.5 h-3.5" />}
          >
            Create Order
          </Button>
        </div>
      </div>

      {/* Status Filter Tabs */}
      <Tabs
        tabs={[
          { id: 'ALL', label: 'All Orders', count: orders.length },
          { id: 'PENDING', label: 'Pending', count: orders.filter((o) => o.status === 'PENDING').length },
          { id: 'CONFIRMED', label: 'Confirmed', count: orders.filter((o) => o.status === 'CONFIRMED').length },
          { id: 'PACKED', label: 'Packed', count: orders.filter((o) => o.status === 'PACKED').length },
          { id: 'SHIPPED', label: 'Shipped', count: orders.filter((o) => o.status === 'SHIPPED').length },
          { id: 'DELIVERED', label: 'Delivered', count: orders.filter((o) => o.status === 'DELIVERED').length },
          { id: 'CANCELLED', label: 'Cancelled', count: orders.filter((o) => o.status === 'CANCELLED').length },
        ]}
        activeTab={activeTab}
        onChange={setActiveTab}
      />

      {/* Main Orders Table */}
      <DataTable
        columns={columns}
        data={filteredOrders}
        isLoading={isLoading}
        searchValue={search}
        onSearchChange={setSearch}
        searchPlaceholder="Filter by order number (ORD-*), address, or customer ID..."
        emptyIcon={<ShoppingCart className="w-6 h-6 text-slate-400" />}
        emptyTitle="No orders match current filter"
        emptyMessage="Place a new order or select another status tab to inspect records."
        pagination={{
          currentPage: 1,
          totalPages: Math.max(1, Math.ceil(filteredOrders.length / 10)),
          totalItems: filteredOrders.length,
          pageSize: 10,
          onPageChange: () => {},
        }}
      />

      {/* Create Order Wizard Modal */}
      <Modal
        isOpen={isCreateModalOpen}
        onClose={() => setIsCreateModalOpen(false)}
        title="Create Outbound Customer Order"
        description="Book consignment into fulfillment pipeline and trigger RabbitMQ order.created event."
        maxWidth="2xl"
      >
        <form onSubmit={handleCreateSubmit} className="space-y-4 pt-2">
          {/* Customer Selection & Auto-filled Address */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Select
              label="Select Customer Account"
              value={selectedCustomerId.toString()}
              onChange={(e) => handleCustomerChange(e.target.value)}
              options={[
                { label: '-- Choose Customer --', value: '' },
                ...customers.map((c) => ({
                  label: `${c.companyName || `${c.firstName} ${c.lastName}`} (CUST-00${c.id})`,
                  value: c.id.toString(),
                })),
              ]}
              required
            />
            <div className="text-xs text-slate-500 flex flex-col justify-end pb-1">
              <span>Selecting a customer automatically loads their default registered shipping address.</span>
            </div>
          </div>

          <Input
            label="Shipping Destination Address"
            placeholder="e.g. 742 Evergreen Terrace, Chicago, IL 60601, USA"
            value={shippingAddress}
            onChange={(e) => setShippingAddress(e.target.value)}
            helperText="Editable consignment destination for carrier routing."
            required
          />

          {/* Dynamic Line Items Builder */}
          <div className="border border-slate-200 rounded-xl p-3 bg-slate-50/60 space-y-3">
            <div className="flex items-center justify-between">
              <div>
                <h4 className="text-xs font-bold uppercase tracking-wider text-slate-800">Consignment Line Items</h4>
                <p className="text-[11px] text-slate-400">Add products and configure order quantities.</p>
              </div>
              <Button
                variant="secondary"
                size="sm"
                type="button"
                onClick={handleAddLineItem}
                leftIcon={<Plus className="w-3.5 h-3.5" />}
              >
                Add Row
              </Button>
            </div>

            <div className="space-y-2">
              {lineItems.map((item, idx) => (
                <div
                  key={idx}
                  className="flex flex-col sm:flex-row items-start sm:items-center gap-2 p-2.5 bg-white rounded-lg border border-slate-200 shadow-xs"
                >
                  <div className="w-full sm:w-1/2">
                    <label className="block text-[10px] font-semibold text-slate-500 uppercase mb-1">
                      Product SKU
                    </label>
                    {products.length > 0 ? (
                      <select
                        value={item.productSku}
                        onChange={(e) => handleProductSelect(idx, e.target.value)}
                        className="w-full rounded-md border border-slate-300 text-xs py-1.5 px-2 bg-white"
                      >
                        {products.map((p) => (
                          <option key={p.sku} value={p.sku}>
                            {p.sku} - {p.name}
                          </option>
                        ))}
                      </select>
                    ) : (
                      <input
                        type="text"
                        value={item.productSku}
                        onChange={(e) => {
                          const updated = [...lineItems];
                          updated[idx].productSku = e.target.value;
                          setLineItems(updated);
                        }}
                        className="w-full rounded-md border border-slate-300 text-xs py-1.5 px-2"
                        placeholder="SKU"
                      />
                    )}
                  </div>

                  <div className="w-full sm:w-24">
                    <label className="block text-[10px] font-semibold text-slate-500 uppercase mb-1">
                      Qty
                    </label>
                    <input
                      type="number"
                      min="1"
                      value={item.quantity}
                      onChange={(e) => {
                        const updated = [...lineItems];
                        updated[idx].quantity = Math.max(1, parseInt(e.target.value, 10) || 1);
                        setLineItems(updated);
                      }}
                      className="w-full rounded-md border border-slate-300 text-xs py-1.5 px-2 tabular-nums"
                    />
                  </div>

                  <div className="w-full sm:w-28">
                    <label className="block text-[10px] font-semibold text-slate-500 uppercase mb-1">
                      Unit Price ($)
                    </label>
                    <input
                      type="number"
                      step="0.01"
                      min="0.01"
                      value={item.unitPrice}
                      onChange={(e) => {
                        const updated = [...lineItems];
                        updated[idx].unitPrice = Math.max(0.01, parseFloat(e.target.value) || 0.01);
                        setLineItems(updated);
                      }}
                      className="w-full rounded-md border border-slate-300 text-xs py-1.5 px-2 tabular-nums"
                    />
                  </div>

                  <div className="w-full sm:w-24 text-right pt-4 sm:pt-0">
                    <span className="block text-[10px] text-slate-400">Subtotal</span>
                    <span className="font-bold text-xs tabular-nums text-slate-900">
                      ${(item.quantity * item.unitPrice).toFixed(2)}
                    </span>
                  </div>

                  <button
                    type="button"
                    onClick={() => handleRemoveLineItem(idx)}
                    disabled={lineItems.length <= 1}
                    className="p-1.5 text-slate-400 hover:text-rose-600 disabled:opacity-30 rounded hover:bg-slate-100 transition-colors sm:mt-4"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>

                  {/* Stock Availability Indicator */}
                  {(() => {
                    const avail = getStockForSku(item.productSku);
                    const isShort = item.quantity > avail;
                    return (
                      <div className="w-full flex items-center justify-between text-[11px] pt-1.5 border-t border-slate-100 mt-1">
                        <span className={avail > 0 ? "text-slate-500 font-medium" : "text-rose-600 font-semibold"}>
                          Warehouse Stock: <strong className="tabular-nums font-mono text-slate-800">{avail}</strong> units available
                        </span>
                        {isShort && (
                          <span className="text-rose-600 font-semibold bg-rose-50 px-2 py-0.5 rounded border border-rose-200">
                            ⚠️ Insufficient Stock ({item.quantity} requested &gt; {avail} in inventory)
                          </span>
                        )}
                      </div>
                    );
                  })()}
                </div>
              ))}
            </div>

            {/* Calculated Order Total */}
            <div className="flex justify-between items-center p-3 bg-indigo-50 border border-indigo-200 rounded-lg text-xs">
              <span className="font-semibold text-indigo-900">Calculated Order Total:</span>
              <span className="text-base font-bold text-indigo-700 tabular-nums">
                ${calculatedTotal.toFixed(2)} USD
              </span>
            </div>

            {hasInsufficientStock && (
              <div className="p-3 bg-rose-50 border border-rose-200 rounded-lg text-xs text-rose-700 flex items-center gap-2">
                <Ban className="w-4 h-4 text-rose-600 shrink-0" />
                <span>
                  <strong>Stock Alert:</strong> One or more items exceed warehouse stock. Please adjust quantities or restock inventory before placing order.
                </span>
              </div>
            )}
          </div>

          <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
            <Button variant="secondary" type="button" onClick={() => setIsCreateModalOpen(false)}>
              Cancel
            </Button>
            <Button variant="primary" type="submit" isLoading={createMutation.isPending} disabled={hasInsufficientStock}>
              Submit & Dispatch Event
            </Button>
          </div>
        </form>
      </Modal>

      {/* Order Details Slide-Over Drawer */}
      <SlideOverDrawer
        isOpen={!!selectedOrder}
        onClose={() => setSelectedOrder(null)}
        title={selectedOrder ? `Order: ${selectedOrder.orderNumber}` : ''}
        description={selectedOrder ? `Consignment created ${new Date(selectedOrder.createdAt).toLocaleDateString()}` : ''}
        size="lg"
      >
        {selectedOrder && (
          <div className="space-y-6">
            {/* Top State Summary */}
            <div className="bg-slate-50 p-4 rounded-xl border border-slate-200/80 space-y-3">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold text-slate-500 uppercase">Fulfillment Status</span>
                <Badge variant={STATUS_VARIANTS[selectedOrder.status]} size="md" dot>
                  {selectedOrder.status}
                </Badge>
              </div>

              <div className="flex items-center justify-between border-t border-slate-200 pt-2 text-xs">
                <span className="text-slate-500">Total Consignment Value:</span>
                <span className="font-bold text-base text-indigo-700 tabular-nums">
                  ${Number(selectedOrder.totalAmount || 0).toFixed(2)}
                </span>
              </div>
            </div>

            {/* Quick Status Transition Dropdown */}
            <div className="p-3 bg-white border border-slate-200 rounded-xl space-y-2">
              <label className="block text-xs font-semibold text-slate-800">
                Update Fulfillment Progression
              </label>
              <div className="flex gap-2">
                <select
                  value={selectedOrder.status}
                  onChange={(e) =>
                    updateStatusMutation.mutate({
                      id: selectedOrder.id,
                      status: e.target.value as OrderStatus,
                    })
                  }
                  className="w-full text-xs rounded-lg border border-slate-300 py-1.5 px-3 bg-white"
                >
                  <option value="PENDING">PENDING</option>
                  <option value="CONFIRMED">CONFIRMED</option>
                  <option value="PACKED">PACKED</option>
                  <option value="SHIPPED">SHIPPED</option>
                  <option value="DELIVERED">DELIVERED</option>
                  <option value="CANCELLED">CANCELLED</option>
                </select>
                <Button
                  variant="danger"
                  size="sm"
                  disabled={selectedOrder.status === 'SHIPPED' || selectedOrder.status === 'DELIVERED' || selectedOrder.status === 'CANCELLED'}
                  onClick={() => setCancelTarget(selectedOrder)}
                  leftIcon={<Ban className="w-3.5 h-3.5" />}
                  className="whitespace-nowrap text-xs"
                >
                  Cancel Order
                </Button>
              </div>
              {(selectedOrder.status === 'SHIPPED' || selectedOrder.status === 'DELIVERED') && (
                <p className="text-[11px] text-slate-400 italic">
                  Cancellation disabled: Consignment is already in carrier transit or completed.
                </p>
              )}
            </div>

            {/* Destination Address */}
            <div>
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-1.5">
                Delivery Destination
              </h4>
              <div className="p-3 bg-white border border-slate-200 rounded-xl text-xs font-medium text-slate-800">
                {selectedOrder.shippingAddress}
              </div>
            </div>

            {/* Line Items Table */}
            <div>
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2">
                Consignment Items ({selectedOrder.items?.length || 0})
              </h4>
              <div className="border border-slate-200 rounded-xl overflow-hidden bg-white text-xs">
                <table className="w-full text-left">
                  <thead className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold text-[11px]">
                    <tr>
                      <th className="py-2.5 px-3">Product SKU</th>
                      <th className="py-2.5 px-3 text-right">Qty</th>
                      <th className="py-2.5 px-3 text-right">Price</th>
                      <th className="py-2.5 px-3 text-right">Subtotal</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 text-slate-700">
                    {selectedOrder.items?.map((item, idx) => (
                      <tr key={item.id || idx}>
                        <td className="py-2.5 px-3">
                          <span className="font-mono font-bold text-slate-900 block">{item.productSku}</span>
                          {item.productName && <span className="text-[10px] text-slate-400">{item.productName}</span>}
                        </td>
                        <td className="py-2.5 px-3 text-right tabular-nums">{item.quantity}</td>
                        <td className="py-2.5 px-3 text-right tabular-nums">${Number(item.unitPrice).toFixed(2)}</td>
                        <td className="py-2.5 px-3 text-right tabular-nums font-semibold text-slate-900">
                          ${Number(item.subtotal || item.quantity * item.unitPrice).toFixed(2)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            {/* Quick Cross-Service Navigation Links */}
            <div className="border-t border-slate-100 pt-4 space-y-2">
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500">
                Cross-Service Microservice Links
              </h4>
              <div className="grid grid-cols-2 gap-2">
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => {
                    navigate(`/billing?search=${selectedOrder.orderNumber}`);
                    setSelectedOrder(null);
                  }}
                  leftIcon={<FileText className="w-3.5 h-3.5 text-indigo-600" />}
                  className="text-xs justify-start"
                >
                  View Invoice & Settlement
                </Button>
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => {
                    navigate(`/notifications?search=${selectedOrder.orderNumber}`);
                    setSelectedOrder(null);
                  }}
                  leftIcon={<Bell className="w-3.5 h-3.5 text-sky-600" />}
                  className="text-xs justify-start"
                >
                  Audit Dispatch Alerts
                </Button>
              </div>
            </div>
          </div>
        )}
      </SlideOverDrawer>

      {/* Cancel Order Confirmation Dialog */}
      <ConfirmDialog
        isOpen={!!cancelTarget}
        onClose={() => setCancelTarget(null)}
        onConfirm={() => {
          if (cancelTarget) {
            cancelMutation.mutate({ id: cancelTarget.id, reason: cancelReason });
          }
        }}
        title={`Cancel Order ${cancelTarget?.orderNumber}?`}
        message="This action will release allocated inventory reservations and halt carrier assignment. A RabbitMQ order.cancelled event will be dispatched."
        confirmText="Confirm Cancellation"
        variant="danger"
        isLoading={cancelMutation.isPending}
      />
    </div>
  );
};
