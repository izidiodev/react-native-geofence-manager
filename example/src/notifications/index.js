/**
 * API pública do módulo de notificações para geofence.
 */

export {
  notifyGeofenceEvent,
  ensureGeofenceChannel,
  normalizeGeofenceEvent,
} from './geofenceNotificationService';
export { GEOFENCE_CHANNEL_ID, EVENT_TYPE_LABELS } from './constants';
