import api from '@/lib/api';

export interface Address {
  id?: number;
  label?: string;
  street: string;
  city: string;
  state?: string;
  postalCode: string;
  country: string;
  isDefault?: boolean;
}

export interface Customer {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;
  companyName?: string;
  active: boolean;
  createdAt?: string;
  updatedAt?: string;
  addresses?: Address[];
}

export interface CreateCustomerRequest {
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;
  companyName?: string;
  initialAddress?: Omit<Address, 'id'>;
}

export interface UpdateCustomerRequest {
  firstName?: string;
  lastName?: string;
  email?: string;
  phone?: string;
  companyName?: string;
  active?: boolean;
}

export const customerService = {
  async getAll(): Promise<Customer[]> {
    const response = await api.get<Customer[]>('/api/customers');
    return response.data;
  },

  async getById(id: number): Promise<Customer> {
    const response = await api.get<Customer>(`/api/customers/${id}`);
    return response.data;
  },

  async create(req: CreateCustomerRequest): Promise<Customer> {
    const response = await api.post<Customer>('/api/customers', req);
    return response.data;
  },

  async update(id: number, req: UpdateCustomerRequest): Promise<Customer> {
    const response = await api.put<Customer>(`/api/customers/${id}`, req);
    return response.data;
  },

  async delete(id: number): Promise<void> {
    await api.delete(`/api/customers/${id}`);
  },

  async addAddress(customerId: number, req: Omit<Address, 'id'>): Promise<Address> {
    const response = await api.post<Address>(`/api/customers/${customerId}/addresses`, req);
    return response.data;
  },

  async getAddresses(customerId: number): Promise<Address[]> {
    const response = await api.get<Address[]>(`/api/customers/${customerId}/addresses`);
    return response.data;
  },
};
