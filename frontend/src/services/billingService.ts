import api from '@/lib/api';

export type InvoiceStatus = 'PENDING' | 'PAID' | 'OVERDUE' | 'CANCELLED' | 'REFUNDED';
export type PaymentMethod = 'CARD' | 'BANK_TRANSFER' | 'COD';
export type ServiceType = 'STANDARD' | 'EXPRESS';

export interface PaymentTransactionResponse {
  id: number;
  transactionReference: string;
  paymentMethod: PaymentMethod;
  amount: number;
  status: string;
  createdAt: string;
}

export interface InvoiceResponse {
  id: number;
  invoiceNumber: string;
  orderId: number;
  orderNumber: string;
  customerId: number;
  subtotal: number;
  shippingFee: number;
  taxAmount: number;
  totalAmount: number;
  status: InvoiceStatus;
  paymentMethod: PaymentMethod;
  issuedAt: string;
  paidAt?: string;
  updatedAt?: string;
  transactions?: PaymentTransactionResponse[];
}

export interface ShippingCalculationRequest {
  weightKg: number;
  distanceKm: number;
  lengthCm?: number;
  widthCm?: number;
  heightCm?: number;
  serviceType: ServiceType;
}

export interface ShippingCalculationResponse {
  actualWeightKg: number;
  volumetricWeightKg: number;
  chargeableWeightKg: number;
  baseFee: number;
  distanceFee: number;
  serviceFee: number;
  totalShippingFee: number;
  serviceType: ServiceType;
}

export interface PayInvoiceRequest {
  paymentMethod: PaymentMethod;
  transactionReference?: string;
  amount: number;
}

export interface CodReconcileRequest {
  driverId: number;
  amount: number;
  notes?: string;
}

export interface CreateInvoiceRequest {
  orderId: number;
  orderNumber: string;
  customerId: number;
  subtotal: number;
  shippingFee: number;
  taxAmount?: number;
  paymentMethod?: PaymentMethod;
}

export const billingService = {
  async getAllInvoices(status?: InvoiceStatus, customerId?: number): Promise<InvoiceResponse[]> {
    const response = await api.get<InvoiceResponse[]>('/api/billing/invoices', {
      params: {
        ...(status ? { status } : {}),
        ...(customerId ? { customerId } : {}),
      },
    });
    return response.data;
  },

  async getInvoiceById(id: number): Promise<InvoiceResponse> {
    const response = await api.get<InvoiceResponse>(`/api/billing/invoices/${id}`);
    return response.data;
  },

  async getInvoiceByOrderNumber(orderNumber: string): Promise<InvoiceResponse> {
    const response = await api.get<InvoiceResponse>(
      `/api/billing/invoices/order/${encodeURIComponent(orderNumber)}`
    );
    return response.data;
  },

  async createInvoice(req: CreateInvoiceRequest): Promise<InvoiceResponse> {
    const response = await api.post<InvoiceResponse>('/api/billing/invoices', req);
    return response.data;
  },

  async payInvoice(id: number, req: PayInvoiceRequest): Promise<InvoiceResponse> {
    const response = await api.post<InvoiceResponse>(`/api/billing/invoices/${id}/pay`, req);
    return response.data;
  },

  async reconcileCod(id: number, req: CodReconcileRequest): Promise<InvoiceResponse> {
    const response = await api.post<InvoiceResponse>(`/api/billing/invoices/${id}/cod-reconcile`, req);
    return response.data;
  },

  async calculateShipping(req: ShippingCalculationRequest): Promise<ShippingCalculationResponse> {
    const response = await api.post<ShippingCalculationResponse>(
      '/api/billing/calculate-shipping',
      req
    );
    return response.data;
  },
};
