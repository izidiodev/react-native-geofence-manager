import NativeGeofence, {
  type Region,
  type GeofenceOptions,
} from './NativeGeofenceManager';
import { AppRegistry, NativeEventEmitter, Platform } from 'react-native';

const emitter = new NativeEventEmitter(NativeGeofence as any);

const MAX_REGIONS = 100;

export type GeofenceEventRegion = {
  id: string;
  name: string;
  city: string;
  latitude: number;
  longitude: number;
  radius: number;
};

export type GeofenceEvent = {
  event: 'onEnter' | 'onExit' | 'onDwell';
  region: GeofenceEventRegion;
  timestamp: number;
};

export type GeofenceBackgroundHandler = (event: GeofenceEvent) => Promise<void>;

export const GeofenceManager = {
  start: (regions: Region[], options?: GeofenceOptions): Promise<void> => {
    if (regions.length > MAX_REGIONS) {
      return Promise.reject(
        new Error(
          `Limite máximo de ${MAX_REGIONS} regiões excedido. Recebido: ${regions.length}`
        )
      );
    }
    return NativeGeofence.start(regions, options ?? {});
  },

  stop: NativeGeofence.stop,

  onEnter: (cb: (region: GeofenceEventRegion) => void) =>
    emitter.addListener('onEnter', cb as any),

  onExit: (cb: (region: GeofenceEventRegion) => void) =>
    emitter.addListener('onExit', cb as any),

  onDwell: (cb: (region: GeofenceEventRegion) => void) =>
    emitter.addListener('onDwell', cb as any),

  registerBackgroundHandler: (handler: GeofenceBackgroundHandler): void => {
    if (Platform.OS !== 'android') {
      return;
    }
    AppRegistry.registerHeadlessTask('GeofenceHeadlessTask', () => handler);
  },
};

export type { Region, GeofenceOptions } from './NativeGeofenceManager';
