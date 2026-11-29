import api from '@/lib/api';

export type DeliveryStatus =
  | 'PENDING_ASSIGNMENT'
  | 'ASSIGNED'
  | 'OUT_FOR_DELIVERY'
  | 'DELIVERED'
  | 'FAILED';

export type VehicleType = 'BIKE' | 'VAN' | 'TRUCK';

export interface DeliveryResponse {
  id: number;
  orderId: number;
  orderNumber: string;
  trackingNumber: string;
  driverId?: number;
  status: DeliveryStatus;
  proofOfDeliveryUrl?: string;
  recipientName?: string;
  notes?: string;
  assignedAt?: string;
  deliveredAt?: string;
  createdAt: string;
  updatedAt?: string;
}

export interface UpdateDeliveryStatusRequest {
  status: DeliveryStatus;
  proofOfDeliveryUrl?: string;
  recipientName?: string;
  notes?: string;
  location?: string;
}

export interface DriverResponse {
  id: number;
  fullName: string;
  phone: string;
  licenseNumber: string;
  vehicleNumber: string;
  vehicleType: VehicleType;
  available: boolean;
  createdAt?: string;
  updatedAt?: string;
}

export interface CreateDriverRequest {
  fullName: string;
  phone: string;
  licenseNumber: string;
  vehicleNumber: string;
  vehicleType: VehicleType;
  available?: boolean;
}

export const deliveryService = {
  async getAllDeliveries(status?: DeliveryStatus, driverId?: number): Promise<DeliveryResponse[]> {
    const response = await api.get<DeliveryResponse[]>('/api/deliveries', {
      params: {
        ...(status ? { status } : {}),
        ...(driverId ? { driverId } : {}),
      },
    });
    return response.data;
  },

  async getDeliveryById(id: number): Promise<DeliveryResponse> {
    const response = await api.get<DeliveryResponse>(`/api/deliveries/${id}`);
    return response.data;
  },

  async getDeliveryByTrackingNumber(trackingNumber: string): Promise<DeliveryResponse> {
    const response = await api.get<DeliveryResponse>(`/api/deliveries/tracking/${encodeURIComponent(trackingNumber)}`);
    return response.data;
  },

  async assignDriver(deliveryId: number, driverId: number): Promise<DeliveryResponse> {
    const response = await api.post<DeliveryResponse>(`/api/deliveries/${deliveryId}/assign`, {
      driverId,
    });
    return response.data;
  },

  async updateDeliveryStatus(
    deliveryId: number,
    req: UpdateDeliveryStatusRequest
  ): Promise<DeliveryResponse> {
    const response = await api.patch<DeliveryResponse>(
      `/api/deliveries/${deliveryId}/status`,
      req
    );
    return response.data;
  },

  async getAllDrivers(available?: boolean): Promise<DriverResponse[]> {
    const response = await api.get<DriverResponse[]>('/api/drivers', {
      params: available !== undefined ? { available } : {},
    });
    return response.data;
  },

  async getDriverById(id: number): Promise<DriverResponse> {
    const response = await api.get<DriverResponse>(`/api/drivers/${id}`);
    return response.data;
  },

  async registerDriver(req: CreateDriverRequest): Promise<DriverResponse> {
    const response = await api.post<DriverResponse>('/api/drivers', req);
    return response.data;
  },

  async updateDriverAvailability(id: number, available: boolean): Promise<DriverResponse> {
    const response = await api.patch<DriverResponse>(`/api/drivers/${id}/availability`, {
      available,
    });
    return response.data;
  },
};
