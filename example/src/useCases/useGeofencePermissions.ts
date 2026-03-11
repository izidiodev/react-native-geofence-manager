import { useEffect, useState, useCallback } from 'react';
import { requestGeofencePermissions } from '../services/permissions';

/**
 * Requests geofence-related permissions on mount and exposes status + retry.
 */
export function useGeofencePermissions(): {
  granted: boolean | null;
  request: () => Promise<void>;
} {
  const [granted, setGranted] = useState<boolean | null>(null);

  const request = useCallback(async () => {
    const ok = await requestGeofencePermissions();
    setGranted(ok);
  }, []);

  useEffect(() => {
    request();
  }, [request]);

  return { granted, request };
}
