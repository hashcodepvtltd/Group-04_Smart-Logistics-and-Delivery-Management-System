import api from '@/lib/api';

export type OrderStatus =
  | 'PENDING'
  | 'CONFIRMED'
  | 'PACKED'
  | 'SHIPPED'
  | 'DELIVERED'
  | 'CANCELLED';

export interface OrderItem {
  id?: number;
  productSku: string;
  productName?: string;
  quantity: number;
  unitPrice: number;
  subtotal?: number;
}

export interface Order {
  id: number;
  orderNumber: string;
  customerId: number;
  shippingAddress: string;
  status: OrderStatus;
  totalAmount: number;
  items: OrderItem[];
  createdAt: string;
  updatedAt?: string;
}

export interface CreateOrderItemRequest {
  productSku: string;
  productName?: string;
  quantity: number;
  unitPrice: number;
}

export interface CreateOrderRequest {
  customerId: number;
  shippingAddress: string;
  items: CreateOrderItemRequest[];
}

export const orderService = {
  async getAll(status?: OrderStatus): Promise<Order[]> {
    const response = await api.get<Order[]>('/api/orders', {
      params: status ? { status } : undefined,
    });
    return response.data;
  },

  async getById(id: number): Promise<Order> {
    const response = await api.get<Order>(`/api/orders/${id}`);
    return response.data;
  },

  async getByOrderNumber(orderNumber: string): Promise<Order> {
    const response = await api.get<Order>(`/api/orders/number/${encodeURIComponent(orderNumber)}`);
    return response.data;
  },

  async getByCustomerId(customerId: number): Promise<Order[]> {
    const response = await api.get<Order[]>(`/api/orders/customer/${customerId}`);
    return response.data;
  },

  async create(req: CreateOrderRequest): Promise<Order> {
    const response = await api.post<Order>('/api/orders', req);
    return response.data;
  },

  async updateStatus(id: number, status: OrderStatus): Promise<Order> {
    const response = await api.patch<Order>(`/api/orders/${id}/status`, { status });
    return response.data;
  },

  async cancel(id: number, reason?: string): Promise<Order> {
    const response = await api.post<Order>(`/api/orders/${id}/cancel`, reason ? { reason } : undefined);
    return response.data;
  },
};
