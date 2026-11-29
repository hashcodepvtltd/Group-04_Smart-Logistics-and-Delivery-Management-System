import api from '@/lib/api';

export type NotificationChannel = 'EMAIL' | 'SMS' | 'PUSH';
export type NotificationStatus = 'PENDING' | 'SENT' | 'FAILED';

export interface NotificationResponse {
  id: number;
  recipientId?: number;
  recipientEmail?: string;
  recipientPhone?: string;
  channel: NotificationChannel;
  eventType: string;
  referenceId?: string;
  subject: string;
  message: string;
  status: NotificationStatus;
  errorMessage?: string;
  sentAt?: string;
  createdAt: string;
}

export interface SendNotificationRequest {
  channel: NotificationChannel;
  recipientEmail?: string;
  recipientPhone?: string;
  recipientId?: number;
  subject: string;
  message: string;
  referenceId?: string;
  eventType?: string;
}

export const notificationService = {
  async getAll(
    eventType?: string,
    channel?: NotificationChannel,
    status?: NotificationStatus
  ): Promise<NotificationResponse[]> {
    const response = await api.get<NotificationResponse[]>('/api/notifications', {
      params: {
        ...(eventType ? { eventType } : {}),
        ...(channel ? { channel } : {}),
        ...(status ? { status } : {}),
      },
    });
    return response.data;
  },

  async getById(id: number): Promise<NotificationResponse> {
    const response = await api.get<NotificationResponse>(`/api/notifications/${id}`);
    return response.data;
  },

  async getByReferenceId(referenceId: string): Promise<NotificationResponse[]> {
    const response = await api.get<NotificationResponse[]>(
      `/api/notifications/reference/${encodeURIComponent(referenceId)}`
    );
    return response.data;
  },

  async send(req: SendNotificationRequest): Promise<NotificationResponse> {
    const response = await api.post<NotificationResponse>('/api/notifications/send', req);
    return response.data;
  },

  async retry(id: number): Promise<NotificationResponse> {
    const response = await api.post<NotificationResponse>(`/api/notifications/${id}/retry`);
    return response.data;
  },
};
