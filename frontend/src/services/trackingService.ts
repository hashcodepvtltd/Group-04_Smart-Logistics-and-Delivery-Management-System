import api from '@/lib/api';

export interface TrackingCheckpointResponse {
  id: number;
  status: string;
  location: string;
  latitude?: number;
  longitude?: number;
  description?: string;
  timestamp: string;
}

export interface ShipmentTrackingResponse {
  id: number;
  trackingNumber: string;
  orderId: number;
  orderNumber: string;
  currentStatus: string;
  currentLocation: string;
  estimatedDeliveryTime?: string;
  createdAt?: string;
  updatedAt?: string;
  checkpoints: TrackingCheckpointResponse[];
}

export interface AddCheckpointRequest {
  status: string;
  location: string;
  latitude?: number;
  longitude?: number;
  description?: string;
  timestamp?: string;
}

export const trackingService = {
  async getByTrackingNumber(trackingNumber: string): Promise<ShipmentTrackingResponse> {
    const response = await api.get<ShipmentTrackingResponse>(
      `/api/tracking/${encodeURIComponent(trackingNumber)}`
    );
    return response.data;
  },

  async getByOrderNumber(orderNumber: string): Promise<ShipmentTrackingResponse> {
    const response = await api.get<ShipmentTrackingResponse>(
      `/api/tracking/order/${encodeURIComponent(orderNumber)}`
    );
    return response.data;
  },

  async addCheckpoint(
    trackingNumber: string,
    req: AddCheckpointRequest
  ): Promise<ShipmentTrackingResponse> {
    const response = await api.post<ShipmentTrackingResponse>(
      `/api/tracking/${encodeURIComponent(trackingNumber)}/checkpoints`,
      req
    );
    return response.data;
  },

  async updateEta(
    trackingNumber: string,
    estimatedDeliveryTime: string
  ): Promise<ShipmentTrackingResponse> {
    const response = await api.patch<ShipmentTrackingResponse>(
      `/api/tracking/${encodeURIComponent(trackingNumber)}/eta`,
      { estimatedDeliveryTime }
    );
    return response.data;
  },
};
