import {
  AppRegistry,
  DeviceEventEmitter,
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

/** Tag para logs da lib (JS); no Android use tag nativa "GeofenceManager" para filtro. */
const LOG_PREFIX = '[GeofenceManager]';

/** Nome da headless task para eventos de geofence (app morto/background). Deve ser usado com registerGeofenceHeadlessTask no index do app. */
export const GEOFENCE_HEADLESS_TASK_NAME = 'GeofenceManagerTransition';

export function addGeofenceEventListener(
  callback: (event: GeofenceEvent) => void
): () => void {
  if (__DEV__) {
    console.log(`${LOG_PREFIX} addGeofenceEventListener: registering listener for "${EVENT_NAME}"`);
  }
  const subscription: EventSubscription = DeviceEventEmitter.addListener(
    EVENT_NAME,
    (payload: unknown) => {
      const event = payload as GeofenceEvent;
      console.log(`${LOG_PREFIX} event received from native: geofenceId=${event?.geofenceId} event=${event?.event}`);
      callback(event);
    }
  );
  return () => {
    if (__DEV__) console.log(`${LOG_PREFIX} addGeofenceEventListener: subscription removed`);
    subscription.remove();
  };
}

export function onGeofenceEvent(
  callback: (event: GeofenceEvent) => void
): () => void {
  return addGeofenceEventListener(callback);
}

/**
 * Registra o handler da headless task para quando o app é acordado por um evento de geofence
 * (app morto ou em background). Deve ser chamado no index do app, antes de AppRegistry.registerComponent.
 *
 * @example
 * // index.js
 * import { AppRegistry } from 'react-native';
 * import { registerGeofenceHeadlessTask } from 'react-native-geofence-manager';
 * import App from './App';
 * import { name as appName } from './app.json';
 *
 * registerGeofenceHeadlessTask((event) => {
 *   console.log('Geofence (headless):', event.geofenceId, event.event);
 * });
 *
 * AppRegistry.registerComponent(appName, () => App);
 */
export function registerGeofenceHeadlessTask(
  callback: (event: GeofenceEvent) => void
): void {
  if (__DEV__) {
    console.log(`${LOG_PREFIX} registerGeofenceHeadlessTask: registering headless task "${GEOFENCE_HEADLESS_TASK_NAME}"`);
  }
  AppRegistry.registerHeadlessTask(
    GEOFENCE_HEADLESS_TASK_NAME,
    () => (data: unknown) => {
      const event = data as GeofenceEvent;
      console.log(`${LOG_PREFIX} headless task invoked: geofenceId=${event?.geofenceId} event=${event?.event}`);
      return Promise.resolve(callback(event));
    }
  );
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
