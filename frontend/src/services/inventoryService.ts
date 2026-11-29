import api from '@/lib/api';

export interface Inventory {
  id: number;
  productId: string;
  totalQuantity: number;
  reservedQuantity: number;
  availableQuantity: number;
  warehouseLocation?: string;
}

export interface AddStockRequest {
  productId: string;
  quantity: number;
  location?: string;
}

export interface ReserveStockRequest {
  productId: string;
  requiredQuantity: number;
  orderId: string;
}

export interface StockAvailabilityResponse {
  productId: string;
  requiredQuantity: number;
  available: boolean;
  availableQuantity: number;
}

export interface StockMovement {
  id: number;
  productId: string;
  quantityChanged: number;
  movementType: 'ADD' | 'RESERVE' | string;
  referenceOrderId?: string;
  createdAt?: string;
}

export const inventoryService = {
  async getAll(): Promise<Inventory[]> {
    const response = await api.get<Inventory[]>('/api/inventory');
    return response.data;
  },

  async getByProductId(productId: string): Promise<Inventory> {
    const response = await api.get<Inventory>(`/api/inventory/${encodeURIComponent(productId)}`);
    return response.data;
  },

  async addStock(req: AddStockRequest): Promise<Inventory> {
    const response = await api.post<Inventory>('/api/inventory/add', req);
    return response.data;
  },

  async reserveStock(req: ReserveStockRequest): Promise<Inventory> {
    const response = await api.post<Inventory>('/api/inventory/reserve', req);
    return response.data;
  },

  async checkAvailability(productId: string, requiredQuantity: number): Promise<StockAvailabilityResponse> {
    const response = await api.get<StockAvailabilityResponse>('/api/inventory/check', {
      params: { productId, requiredQuantity },
    });
    return response.data;
  },

  async getMovements(productId: string): Promise<StockMovement[]> {
    const response = await api.get<StockMovement[]>(`/api/inventory/${encodeURIComponent(productId)}/movements`);
    return response.data;
  },
};
