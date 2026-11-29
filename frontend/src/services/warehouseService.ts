import api from '@/lib/api';

export type TaskStatus =
  | 'PENDING_PICK'
  | 'PICKING'
  | 'PACKED'
  | 'READY_FOR_DISPATCH'
  | 'DISPATCHED';

export interface WarehouseResponse {
  id: number;
  code: string;
  name: string;
  city: string;
  address: string;
  capacity: number;
  active: boolean;
  createdAt?: string;
  updatedAt?: string;
}

export interface CreateWarehouseRequest {
  code: string;
  name: string;
  city: string;
  address: string;
  capacity: number;
  active?: boolean;
}

export interface FulfillmentTaskResponse {
  id: number;
  orderId: number;
  orderNumber: string;
  warehouseId: number;
  status: TaskStatus;
  assignedStaff?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface AssignTaskRequest {
  orderId: number;
  orderNumber: string;
  warehouseId: number;
  assignedStaff?: string;
}

export interface UpdateTaskStatusRequest {
  status: TaskStatus;
  assignedStaff?: string;
}

export const warehouseService = {
  async getAllWarehouses(): Promise<WarehouseResponse[]> {
    const response = await api.get<WarehouseResponse[]>('/api/warehouses');
    return response.data;
  },

  async getWarehouseById(id: number): Promise<WarehouseResponse> {
    const response = await api.get<WarehouseResponse>(`/api/warehouses/${id}`);
    return response.data;
  },

  async createWarehouse(req: CreateWarehouseRequest): Promise<WarehouseResponse> {
    const response = await api.post<WarehouseResponse>('/api/warehouses', req);
    return response.data;
  },

  async getTasks(status?: TaskStatus, warehouseId?: number): Promise<FulfillmentTaskResponse[]> {
    const response = await api.get<FulfillmentTaskResponse[]>('/api/warehouses/tasks', {
      params: {
        ...(status ? { status } : {}),
        ...(warehouseId ? { warehouseId } : {}),
      },
    });
    return response.data;
  },

  async assignTask(req: AssignTaskRequest): Promise<FulfillmentTaskResponse> {
    const response = await api.post<FulfillmentTaskResponse>('/api/warehouses/tasks', req);
    return response.data;
  },

  async updateTaskStatus(
    taskId: number,
    status: TaskStatus,
    assignedStaff?: string
  ): Promise<FulfillmentTaskResponse> {
    const response = await api.patch<FulfillmentTaskResponse>(
      `/api/warehouses/tasks/${taskId}/status`,
      { status, assignedStaff }
    );
    return response.data;
  },
};
