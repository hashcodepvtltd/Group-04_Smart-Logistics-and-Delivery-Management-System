import api from '@/lib/api';
import { Order, OrderStatus } from './orderService';
import { Inventory } from './inventoryService';

export interface DeliverySummary {
  id: number;
  trackingNumber: string;
  orderNumber: string;
  status: string;
  destinationAddress: string;
}

export interface InvoiceSummary {
  id: number;
  invoiceNumber: string;
  orderNumber: string;
  totalAmount: number;
  status: 'PENDING' | 'PAID' | 'CANCELLED';
}

export interface DashboardMetrics {
  totalOrders: number;
  activeDeliveries: number;
  pendingRevenue: number;
  lowStockCount: number;
  ordersByStatus: { status: OrderStatus; count: number }[];
  recentOrders: Order[];
  lowStockItems: Inventory[];
  servicesStatus: {
    orders: boolean;
    inventory: boolean;
    deliveries: boolean;
    billing: boolean;
  };
}

export const dashboardService = {
  async getMetrics(): Promise<DashboardMetrics> {
    const [ordersResult, inventoryResult, deliveriesResult, invoicesResult] =
      await Promise.allSettled([
        api.get<Order[]>('/api/orders'),
        api.get<Inventory[]>('/api/inventory'),
        api.get<DeliverySummary[]>('/api/deliveries'),
        api.get<InvoiceSummary[]>('/api/billing/invoices'),
      ]);

    const orders: Order[] = ordersResult.status === 'fulfilled' ? ordersResult.value.data : [];
    const inventory: Inventory[] =
      inventoryResult.status === 'fulfilled' ? inventoryResult.value.data : [];
    const deliveries: DeliverySummary[] =
      deliveriesResult.status === 'fulfilled' ? deliveriesResult.value.data : [];
    const invoices: InvoiceSummary[] =
      invoicesResult.status === 'fulfilled' ? invoicesResult.value.data : [];

    // Calculate low stock items (available <= 10)
    const lowStockItems = inventory.filter((item) => (item.availableQuantity ?? 0) <= 10);

    // Calculate pending revenue from invoices or orders
    const pendingRevenue = invoices
      .filter((inv) => inv.status === 'PENDING')
      .reduce((sum, inv) => sum + (Number(inv.totalAmount) || 0), 0);

    // Calculate active deliveries
    const activeDeliveries = deliveries.filter(
      (d) => d.status !== 'DELIVERED' && d.status !== 'CANCELLED'
    ).length;

    // Group orders by status
    const statusCounts: Record<OrderStatus, number> = {
      PENDING: 0,
      CONFIRMED: 0,
      PACKED: 0,
      SHIPPED: 0,
      DELIVERED: 0,
      CANCELLED: 0,
    };

    orders.forEach((o) => {
      if (statusCounts[o.status] !== undefined) {
        statusCounts[o.status]++;
      }
    });

    const ordersByStatus = (Object.keys(statusCounts) as OrderStatus[]).map((status) => ({
      status,
      count: statusCounts[status],
    }));

    return {
      totalOrders: orders.length,
      activeDeliveries: activeDeliveries > 0 ? activeDeliveries : deliveries.length,
      pendingRevenue,
      lowStockCount: lowStockItems.length,
      ordersByStatus,
      recentOrders: orders.slice(0, 10),
      lowStockItems,
      servicesStatus: {
        orders: ordersResult.status === 'fulfilled',
        inventory: inventoryResult.status === 'fulfilled',
        deliveries: deliveriesResult.status === 'fulfilled',
        billing: invoicesResult.status === 'fulfilled',
      },
    };
  },

  async calculateShipping(req: {
    originZip: string;
    destinationZip: string;
    weightKg: number;
    deliveryType: 'STANDARD' | 'EXPRESS';
  }) {
    const response = await api.post('/api/billing/calculate-shipping', req);
    return response.data;
  },
};
