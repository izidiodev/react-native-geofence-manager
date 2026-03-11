/**
 * Constantes do canal e rótulos de notificação para eventos de geofence.
 * Centralizadas para evitar magic strings e facilitar manutenção.
 */

export const GEOFENCE_CHANNEL_ID = 'geofence-events';

export const EVENT_TYPE_LABELS = {
  enter: 'Entrada',
  exit: 'Saída',
  dwell: 'Permanência',
};
