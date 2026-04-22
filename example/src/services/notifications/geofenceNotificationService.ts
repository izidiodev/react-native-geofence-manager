/**
 * Local notification service for geofence events.
 * Single responsibility: show a notification with the triggered geofence data.
 * Loads Notifee defensively so the app still runs if the native module is missing.
 *
 * Used by the headless task (entry) and by the foreground App.
 */

import { GEOFENCE_CHANNEL_ID, EVENT_TYPE_LABELS } from './constants';
import { logger } from '../../shared/logger';

export type NormalizedGeofenceEvent = {
  geofenceId: string;
  event: string;
  title?: string;
  description?: string;
  configId?: string;
  latitude?: number;
  longitude?: number;
  radius?: number;
};

let notifeeModule: typeof import('@notifee/react-native') | null = null;
let notifeeLoadError: unknown = null;

function getNotifee(): typeof import('@notifee/react-native') | null {
  if (notifeeModule !== null) return notifeeModule;
  if (notifeeLoadError !== null) return null;
  try {
    notifeeModule = require('@notifee/react-native');
    return notifeeModule;
  } catch (e) {
    notifeeLoadError = e;
    logger.warn('Notifee not available', e);
    return null;
  }
}

function readTransitionBranch(
  raw: Record<string, unknown>,
  event: string
): { title?: string; description?: string; configId?: string } {
  const branch = raw[event];
  if (!branch || typeof branch !== 'object') return {};
  const b = branch as Record<string, unknown>;
  return {
    title: b.title != null ? String(b.title) : undefined,
    description: b.description != null ? String(b.description) : undefined,
    configId: b.id != null ? String(b.id) : undefined,
  };
}

/**
 * Normalizes the event payload to a stable internal format (headless may send different field names).
 */
export function normalizeGeofenceEvent(
  payload: unknown
): NormalizedGeofenceEvent {
  if (!payload || typeof payload !== 'object') {
    return { geofenceId: '?', event: 'enter' };
  }
  const raw = payload as Record<string, unknown>;
  const event = String(raw.event ?? 'enter');
  const branch = readTransitionBranch(raw, event);
  return {
    geofenceId: String(raw.geofenceId ?? raw.requestId ?? '?'),
    event,
    title: branch.title,
    description: branch.description,
    configId: branch.configId,
    latitude: typeof raw.latitude === 'number' ? raw.latitude : undefined,
    longitude: typeof raw.longitude === 'number' ? raw.longitude : undefined,
    radius: typeof raw.radius === 'number' ? raw.radius : undefined,
  };
}

/**
 * Ensures the notification channel exists (idempotent). No-op if Notifee is unavailable.
 */
export async function ensureGeofenceChannel(): Promise<string> {
  const mod = getNotifee();
  if (!mod) return '';
  const notifee = mod.default ?? mod;
  const { AndroidImportance } = mod;
  return await notifee.createChannel({
    id: GEOFENCE_CHANNEL_ID,
    name: 'Geofence events',
    importance: AndroidImportance.HIGH,
  });
}

function buildNotificationTitle(eventType: string): string {
  const label = EVENT_TYPE_LABELS[eventType] ?? eventType;
  return `Geofence: ${label}`;
}

function buildNotificationBody(ev: NormalizedGeofenceEvent): string {
  const parts: string[] = [];
  if (ev.title) parts.push(ev.title);
  parts.push(`ID: ${ev.geofenceId}`);
  if (ev.latitude != null && ev.longitude != null) {
    const coords = `${ev.latitude.toFixed(5)}, ${ev.longitude.toFixed(5)}`;
    const radius =
      ev.radius != null ? ` · Radius ${Math.round(ev.radius)} m` : '';
    parts.push(`${coords}${radius}`);
  }
  return parts.join(' · ');
}

/**
 * Displays a local notification with the triggered geofence data.
 * No-op if Notifee is unavailable.
 */
export async function notifyGeofenceEvent(
  eventPayload: unknown
): Promise<void> {
  const mod = getNotifee();
  if (!mod) return;

  const notifee = mod.default ?? mod;
  const ev = normalizeGeofenceEvent(eventPayload);
  const channelId = await ensureGeofenceChannel();
  const title = buildNotificationTitle(ev.event);
  const body = buildNotificationBody(ev);
  const notificationId = `geofence-${ev.geofenceId}-${Date.now()}`;

  await notifee.displayNotification({
    id: notificationId,
    title,
    body,
    android: {
      channelId,
      pressAction: { id: 'default' },
      autoCancel: true,
    },
  });
}
