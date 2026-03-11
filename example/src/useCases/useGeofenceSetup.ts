import { useEffect } from 'react';
import {
  addGeofences,
  addGeofenceEventListener,
  type GeofenceEvent,
  type GeofenceModel,
} from 'react-native-geofence-manager';
import {
  notifyGeofenceEvent,
  ensureGeofenceChannel,
} from '../services/notifications';
import { logger } from '../shared/logger';

/**
 * When permissions are granted, creates the notification channel, registers geofences,
 * and subscribes to events to show notifications. Cleans up the listener on unmount.
 */
export function useGeofenceSetup(
  geofences: GeofenceModel[],
  permissionsGranted: boolean
): void {
  useEffect(() => {
    if (!permissionsGranted || geofences.length === 0) return;

    let cancelled = false;

    (async () => {
      try {
        await ensureGeofenceChannel();
        if (cancelled) return;
        await addGeofences(geofences);
      } catch (e) {
        logger.warn('Geofence setup failed', e);
      }
    })();

    const unsubscribe = addGeofenceEventListener((event: GeofenceEvent) => {
      notifyGeofenceEvent(event).catch((err) => {
        logger.warn('Failed to show geofence notification', err);
      });
    });

    return () => {
      cancelled = true;
      unsubscribe();
    };
  }, [permissionsGranted, geofences]);
}
