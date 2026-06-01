import type { ApiEnvelope } from './types';

export type ServiceName = 'identity' | 'listing' | 'search' | 'booking' | 'payment' | 'notification' | 'trust' | 'analytics' | 'ai';

const serviceBaseUrls: Record<ServiceName, string> = {
  identity: import.meta.env.VITE_IDENTITY_BASE_URL ?? 'http://localhost:8081',
  listing: import.meta.env.VITE_LISTING_BASE_URL ?? 'http://localhost:8082',
  search: import.meta.env.VITE_SEARCH_BASE_URL ?? 'http://localhost:8083',
  booking: import.meta.env.VITE_BOOKING_BASE_URL ?? 'http://localhost:8084',
  payment: import.meta.env.VITE_PAYMENT_BASE_URL ?? 'http://localhost:8085',
  notification: import.meta.env.VITE_NOTIFICATION_BASE_URL ?? 'http://localhost:8086',
  trust: import.meta.env.VITE_TRUST_BASE_URL ?? 'http://localhost:8087',
  analytics: import.meta.env.VITE_ANALYTICS_BASE_URL ?? 'http://localhost:8088',
  ai: import.meta.env.VITE_AI_BASE_URL ?? 'http://localhost:8089'
};

export async function serviceFetch<T>(service: ServiceName, path: string, options: RequestInit = {}, token?: string): Promise<T> {
  const headers = new Headers(options.headers ?? {});
  if (!headers.has('Content-Type') && options.body) {
    headers.set('Content-Type', 'application/json');
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const response = await fetch(`${serviceBaseUrls[service]}${path}`, {
    ...options,
    headers,
  });
  const payload = (await response.json()) as ApiEnvelope<T>;
  if (!response.ok || !payload.success) {
    throw new Error(payload.error?.message ?? 'Request failed');
  }
  return payload.data;
}
