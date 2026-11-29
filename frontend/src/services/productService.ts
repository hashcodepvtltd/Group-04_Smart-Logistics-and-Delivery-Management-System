import api from '@/lib/api';

export interface Product {
  id?: number;
  sku: string;
  name: string;
  description?: string;
  weight?: number;
  dimensions?: string;
}

export const productService = {
  async getAll(): Promise<Product[]> {
    const response = await api.get<Product[]>('/api/products');
    return response.data;
  },

  async getById(id: number): Promise<Product> {
    const response = await api.get<Product>(`/api/products/${id}`);
    return response.data;
  },

  async getBySku(sku: string): Promise<Product> {
    const response = await api.get<Product>(`/api/products/sku/${encodeURIComponent(sku)}`);
    return response.data;
  },

  async create(product: Omit<Product, 'id'>): Promise<Product> {
    const response = await api.post<Product>('/api/products', product);
    return response.data;
  },

  async update(id: number, product: Partial<Product>): Promise<Product> {
    const response = await api.put<Product>(`/api/products/${id}`, product);
    return response.data;
  },

  async delete(id: number): Promise<void> {
    await api.delete(`/api/products/${id}`);
  },
};
