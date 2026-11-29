import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';
import { toast } from 'sonner';
import { getAuthToken, clearAuthSession } from './keycloak';
import { telemetryBus, inferServiceFromUrl } from './telemetry';

const BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

export const api = axios.create({
  baseURL: BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
  withCredentials: true,
});

// Request interceptor for Bearer Token & Telemetry Timer
api.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    (config as any)._startTime = performance.now();
    const token = getAuthToken();
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response interceptor for unified toasts, telemetry capture, and error handling
api.interceptors.response.use(
  (response) => {
    try {
      const startTime = (response.config as any)?._startTime || performance.now();
      const latencyMs = Math.max(1, Math.round(performance.now() - startTime));
      const { serviceId, port } = inferServiceFromUrl(response.config.url);

      let reqPayload = null;
      try {
        reqPayload = typeof response.config.data === 'string' ? JSON.parse(response.config.data) : response.config.data;
      } catch {
        reqPayload = response.config.data;
      }

      telemetryBus.record({
        id: `trace_${Date.now()}_${Math.random().toString(36).substring(2, 7)}`,
        timestamp: new Date().toLocaleTimeString(),
        fromService: 'client',
        toService: serviceId,
        targetPort: port,
        protocol: 'HTTP/REST',
        method: (response.config.method?.toUpperCase() as any) || 'GET',
        url: response.config.url || '',
        headers: {
          Authorization: response.config.headers?.Authorization ? 'Bearer eyJhbGci...' : 'None',
          'Content-Type': String(response.config.headers?.['Content-Type'] || 'application/json'),
        },
        requestPayload: reqPayload,
        responseStatus: response.status,
        responsePayload: response.data,
        latencyMs,
        isError: false,
      });
    } catch (e) {
      console.warn('Telemetry recording error:', e);
    }

    return response;
  },
  (error: AxiosError<{ message?: string; errors?: Record<string, string[]> }>) => {
    try {
      const config = error.config;
      if (config) {
        const startTime = (config as any)?._startTime || performance.now();
        const latencyMs = Math.max(1, Math.round(performance.now() - startTime));
        const { serviceId, port } = inferServiceFromUrl(config.url);

        let reqPayload = null;
        try {
          reqPayload = typeof config.data === 'string' ? JSON.parse(config.data) : config.data;
        } catch {
          reqPayload = config.data;
        }

        telemetryBus.record({
          id: `trace_err_${Date.now()}_${Math.random().toString(36).substring(2, 7)}`,
          timestamp: new Date().toLocaleTimeString(),
          fromService: 'client',
          toService: serviceId,
          targetPort: port,
          protocol: 'HTTP/REST',
          method: (config.method?.toUpperCase() as any) || 'GET',
          url: config.url || '',
          headers: {
            Authorization: config.headers?.Authorization ? 'Bearer eyJhbGci...' : 'None',
          },
          requestPayload: reqPayload,
          responseStatus: error.response?.status || 500,
          responsePayload: error.response?.data || { error: error.message },
          latencyMs,
          isError: true,
        });
      }
    } catch (e) {
      console.warn('Telemetry error recording failed:', e);
    }

    if (!error.response) {
      // Network/CORS/Connection error
      toast.error('Network Error', {
        description: 'Unable to reach the LogiFlow API Gateway on ' + BASE_URL + '. Check if backend services are running.',
      });
      return Promise.reject(error);
    }

    const { status, data } = error.response;
    const errorMessage = data?.message || error.message || 'An unexpected error occurred.';

    switch (status) {
      case 400:
        toast.error('Invalid Request (400)', {
          description: errorMessage,
        });
        break;
      case 401:
        clearAuthSession();
        toast.warning('Session Expired / Unauthorized (401)', {
          description: 'Please authenticate with Keycloak to access logistics data.',
        });
        if (window.location.pathname !== '/login') {
          window.location.href = '/login';
        }
        break;
      case 403:
        toast.error('Permission Denied (403)', {
          description: 'You do not have the required role to access this logistics resource.',
        });
        break;
      case 404:
        toast.error('Resource Not Found (404)', {
          description: errorMessage,
        });
        break;
      case 409:
        toast.error('Conflict (409)', {
          description: errorMessage,
        });
        break;
      case 500:
      case 502:
      case 503:
      case 504:
        toast.error(`Service Error (${status})`, {
          description: errorMessage || 'Microservice encountered an internal error.',
        });
        break;
      default:
        toast.error('Operation Failed', {
          description: errorMessage,
        });
    }

    return Promise.reject(error);
  }
);

export default api;
