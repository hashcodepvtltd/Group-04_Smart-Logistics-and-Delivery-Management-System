/**
 * LogiFlow Real-Time Microservices Telemetry Event Bus
 * Captures live HTTP and AMQP traffic across the distributed cluster.
 */

export interface LiveTelemetryEvent {
  id: string;
  timestamp: string;
  fromService: string;
  toService: string;
  targetPort: number;
  protocol: 'HTTP/REST' | 'AMQP/RabbitMQ' | 'OAuth2/OIDC';
  method: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE' | 'PUBLISH' | 'CONSUME';
  url: string;
  headers: Record<string, string>;
  requestPayload?: any;
  responseStatus: number;
  responsePayload?: any;
  latencyMs: number;
  isError?: boolean;
}

type TelemetryListener = (event: LiveTelemetryEvent) => void;

class TelemetryEventBus {
  private listeners: Set<TelemetryListener> = new Set();
  private history: LiveTelemetryEvent[] = [];
  private maxHistory = 100;
  private activeTransaction: { from: string; to: string; timestamp: number } | null = null;
  private activeTransactionTimer: any = null;

  public subscribe(listener: TelemetryListener): () => void {
    this.listeners.add(listener);
    return () => {
      this.listeners.delete(listener);
    };
  }

  public record(event: LiveTelemetryEvent): void {
    this.history.unshift(event);
    if (this.history.length > this.maxHistory) {
      this.history.pop();
    }

    // Set active transmission for animation
    this.activeTransaction = {
      from: event.fromService,
      to: event.toService,
      timestamp: Date.now(),
    };

    if (this.activeTransactionTimer) {
      clearTimeout(this.activeTransactionTimer);
    }
    this.activeTransactionTimer = setTimeout(() => {
      this.activeTransaction = null;
      this.notifyListeners(event);
    }, 2500);

    this.notifyListeners(event);
  }

  public getHistory(): LiveTelemetryEvent[] {
    return [...this.history];
  }

  public getActiveTransaction() {
    return this.activeTransaction;
  }

  public clear(): void {
    this.history = [];
    this.activeTransaction = null;
  }

  private notifyListeners(event: LiveTelemetryEvent): void {
    this.listeners.forEach((listener) => {
      try {
        listener(event);
      } catch (err) {
        console.error('Error in telemetry listener:', err);
      }
    });
  }
}

export const telemetryBus = new TelemetryEventBus();

/**
 * Infer destination microservice node and port from URL path
 */
export function inferServiceFromUrl(url: string = ''): { serviceId: string; port: number } {
  const cleanUrl = url.toLowerCase();
  if (cleanUrl.includes('/api/products')) {
    return { serviceId: 'product', port: 8082 };
  }
  if (cleanUrl.includes('/api/inventory')) {
    return { serviceId: 'inventory', port: 8083 };
  }
  if (cleanUrl.includes('/api/orders')) {
    return { serviceId: 'order', port: 8084 };
  }
  if (cleanUrl.includes('/api/warehouses')) {
    return { serviceId: 'warehouse', port: 8085 };
  }
  if (cleanUrl.includes('/api/deliveries') || cleanUrl.includes('/api/drivers')) {
    return { serviceId: 'delivery', port: 8086 };
  }
  if (cleanUrl.includes('/api/tracking')) {
    return { serviceId: 'tracking', port: 8087 };
  }
  if (cleanUrl.includes('/api/billing')) {
    return { serviceId: 'billing', port: 8088 };
  }
  if (cleanUrl.includes('/api/notifications')) {
    return { serviceId: 'notification', port: 8089 };
  }
  if (cleanUrl.includes('/api/customers')) {
    return { serviceId: 'customer', port: 8081 };
  }
  if (cleanUrl.includes('/realms/logiflow') || cleanUrl.includes('/protocol/openid-connect')) {
    return { serviceId: 'keycloak', port: 8090 };
  }
  return { serviceId: 'gateway', port: 8080 };
}
