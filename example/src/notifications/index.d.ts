/**
 * Declaração de tipos para o módulo de notificações (JS).
 */

export function notifyGeofenceEvent(eventPayload: unknown): Promise<void>;
export function ensureGeofenceChannel(): Promise<string>;
export function normalizeGeofenceEvent(payload: unknown): {
  geofenceId: string;
  event: string;
  name?: string;
  latitude?: number;
  longitude?: number;
  radius?: number;
};

export const GEOFENCE_CHANNEL_ID: string;
export const EVENT_TYPE_LABELS: Record<string, string>;
