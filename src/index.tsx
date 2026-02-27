import {
  NativeEventEmitter,
  NativeModules,
  type EventSubscription,
} from 'react-native';
import NativeGeofenceManager from './NativeGeofenceManager';
import type {
  GeofenceEvent,
  GeofenceModel,
} from './models/index';

export type {
  GeofenceEventType,
  GeofenceEvent,
  GeofenceModel,
} from './models/index';

const EVENT_NAME = 'onGeofenceTransition';

const eventEmitter =
  NativeModules.GeofenceManager != null
    ? new NativeEventEmitter(NativeModules.GeofenceManager)
    : null;

export function addGeofenceEventListener(
  callback: (event: GeofenceEvent) => void
): () => void {
  if (eventEmitter == null) {
    return () => {};
  }
  const subscription: EventSubscription = eventEmitter.addListener(
    EVENT_NAME,
    (payload: unknown) => callback(payload as GeofenceEvent)
  );
  return () => subscription.remove();
}

export function onGeofenceEvent(
  callback: (event: GeofenceEvent) => void
): () => void {
  return addGeofenceEventListener(callback);
}

const addGeofences = (geofences: GeofenceModel[]): Promise<boolean> => {
  return NativeGeofenceManager.addGeofences(geofences);
};

const removeAllGeofences = (): Promise<boolean> => {
  return NativeGeofenceManager.removeAllGeofences();
};

export {
  addGeofences,
  removeAllGeofences,
};
