import {
  AppRegistry,
  DeviceEventEmitter,
  type EventSubscription,
} from 'react-native';
import NativeGeofenceManager from './NativeGeofenceManager';
import type { GeofenceEvent, GeofenceModel } from './models/index';

export type {
  GeofenceEventType,
  GeofenceEvent,
  GeofenceModel,
  GeofenceTransitionConfig,
} from './models/index';

const EVENT_NAME = 'onGeofenceTransition';

/** Nome da headless task para eventos de geofence (app morto/background). Deve ser usado com registerGeofenceHeadlessTask no index do app. */
export const GEOFENCE_HEADLESS_TASK_NAME = 'GeofenceManagerTransition';

export function addGeofenceEventListener(
  callback: (event: GeofenceEvent) => void
): () => void {
  const subscription: EventSubscription = DeviceEventEmitter.addListener(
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

/**
 * Registra o handler da headless task para quando o app é acordado por um evento de geofence
 * (app morto ou em background). Deve ser chamado no index do app, antes de AppRegistry.registerComponent.
 */
export function registerGeofenceHeadlessTask(
  callback: (event: GeofenceEvent) => void
): void {
  AppRegistry.registerHeadlessTask(
    GEOFENCE_HEADLESS_TASK_NAME,
    () => (data: unknown) => Promise.resolve(callback(data as GeofenceEvent))
  );
}

const addGeofences = (geofences: GeofenceModel[]): Promise<boolean> => {
  return NativeGeofenceManager.addGeofences(geofences);
};

const removeAllGeofences = (): Promise<boolean> => {
  return NativeGeofenceManager.removeAllGeofences();
};

export { addGeofences, removeAllGeofences };
