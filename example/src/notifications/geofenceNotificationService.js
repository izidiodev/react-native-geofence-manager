/**
 * Serviço de notificação local para eventos de geofence.
 * Responsabilidade única: exibir notificação com dados da geofence disparada.
 * Carrega Notifee de forma defensiva para o app abrir mesmo sem o módulo nativo.
 *
 * Usado no headless (index.js) e no foreground (App).
 */

import { GEOFENCE_CHANNEL_ID, EVENT_TYPE_LABELS } from './constants';
import { log, warn, error } from '../logger';

/** @type {import('@notifee/react-native') | null} */
let notifeeModule = null;
let notifeeLoadError = null;

/**
 * Obtém o módulo Notifee. Carrega uma vez; se falhar, retorna null e o serviço vira no-op.
 * @returns {import('@notifee/react-native') | null}
 */
function getNotifee() {
  if (notifeeModule !== null) return notifeeModule;
  if (notifeeLoadError !== null) return null;
  try {
    notifeeModule = require('@notifee/react-native');
    return notifeeModule;
  } catch (e) {
    notifeeLoadError = e;
    if (typeof __DEV__ !== 'undefined' && __DEV__) {
      console.warn('[notifications] Notifee não disponível:', e?.message ?? e);
    }
    return null;
  }
}

/**
 * Formato normalizado do evento (headless pode enviar objeto nativo com nomes diferentes).
 * @typedef {{ geofenceId: string, event: string, name?: string, latitude?: number, longitude?: number, radius?: number }} NormalizedGeofenceEvent
 */

/**
 * Normaliza o payload do evento para um formato interno estável.
 * @param {unknown} payload - Evento vindo do headless ou do listener JS.
 * @returns {NormalizedGeofenceEvent}
 */
export function normalizeGeofenceEvent(payload) {
  if (!payload || typeof payload !== 'object') {
    return { geofenceId: '?', event: 'enter', name: '' };
  }
  const raw = /** @type {Record<string, unknown>} */ (payload);
  return {
    geofenceId: String(raw.geofenceId ?? raw.requestId ?? '?'),
    event: String(raw.event ?? 'enter'),
    name: raw.name != null ? String(raw.name) : '',
    latitude: typeof raw.latitude === 'number' ? raw.latitude : undefined,
    longitude: typeof raw.longitude === 'number' ? raw.longitude : undefined,
    radius: typeof raw.radius === 'number' ? raw.radius : undefined,
  };
}

/**
 * Garante que o canal de notificação existe (idempotente).
 * No-op se Notifee não estiver disponível.
 * @returns {Promise<string>} ID do canal ou string vazia
 */
export async function ensureGeofenceChannel() {
  const mod = getNotifee();
  if (!mod) return '';
  const notifee = mod.default ?? mod;
  const { AndroidImportance } = mod;
  return await notifee.createChannel({
    id: GEOFENCE_CHANNEL_ID,
    name: 'Eventos de Geofence',
    importance: AndroidImportance.HIGH,
  });
}

/**
 * Monta o título da notificação a partir do tipo de evento.
 * @param {string} eventType - 'enter' | 'exit' | 'dwell'
 * @returns {string}
 */
function buildNotificationTitle(eventType) {
  const label = EVENT_TYPE_LABELS[eventType] ?? eventType;
  return `Geofence: ${label}`;
}

/**
 * Monta o corpo da notificação com dados da geofence (nome, id, localização, raio).
 * @param {NormalizedGeofenceEvent} ev
 * @returns {string}
 */
function buildNotificationBody(ev) {
  const parts = [];
  if (ev.name) parts.push(ev.name);
  parts.push(`ID: ${ev.geofenceId}`);
  if (ev.latitude != null && ev.longitude != null) {
    const coords = `${ev.latitude.toFixed(5)}, ${ev.longitude.toFixed(5)}`;
    const radius = ev.radius != null ? ` · Raio ${Math.round(ev.radius)} m` : '';
    parts.push(`${coords}${radius}`);
  }
  return parts.join(' · ');
}

/**
 * Exibe uma notificação local com os dados da geofence disparada.
 * No-op se Notifee não estiver disponível (app continua abrindo).
 *
 * @param {unknown} eventPayload - Evento bruto (headless ou listener).
 * @returns {Promise<void>}
 */
export async function notifyGeofenceEvent(eventPayload) {
  log('notifyGeofenceEvent: início', eventPayload?.geofenceId, eventPayload?.event);
  const mod = getNotifee();
  if (!mod) {
    warn('notifyGeofenceEvent: Notifee não disponível, ignorando');
    return;
  }

  const notifee = mod.default ?? mod;
  const ev = normalizeGeofenceEvent(eventPayload);
  log('notifyGeofenceEvent: evento normalizado', ev.geofenceId, ev.event);
  const channelId = await ensureGeofenceChannel();
  const title = buildNotificationTitle(ev.event);
  const body = buildNotificationBody(ev);
  const notificationId = `geofence-${ev.geofenceId}-${Date.now()}`;
  log('notifyGeofenceEvent: exibindo notificação', notificationId, title);

  try {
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
    log('notifyGeofenceEvent: notificação exibida com sucesso', notificationId);
  } catch (e) {
    error('notifyGeofenceEvent: falha ao exibir', e);
    throw e;
  }
}
