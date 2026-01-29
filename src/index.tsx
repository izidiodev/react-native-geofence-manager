import NativeGeofence, {
  type Region,
  type GeofenceOptions,
} from './NativeGeofenceManager';
import { AppRegistry, NativeEventEmitter, Platform } from 'react-native';

const emitter = NativeGeofence
  ? new NativeEventEmitter(NativeGeofence as any)
  : null;

const MAX_REGIONS = 100;

export type GeofenceEventRegion = {
  id: string;
  name: string;
  data: string;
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

const notLinkedError = () =>
  Promise.reject(
    new Error(
      '❌ react-native-geofence-manager: Native module not linked. Rebuild your app.'
    )
  );

export const GeofenceManager = {
  start: (regions: Region[], options?: GeofenceOptions): Promise<void> => {
    if (!NativeGeofence) return notLinkedError();
    if (regions.length > MAX_REGIONS) {
      return Promise.reject(
        new Error(
          `Limite máximo de ${MAX_REGIONS} regiões excedido. Recebido: ${regions.length}`
        )
      );
    }
    return NativeGeofence.start(regions, options ?? {}).then(() => {
      console.log('✅ react-native-geofence-manager: Geofencing started successfully');
    });
  },

  stop: (): Promise<void> => {
    if (!NativeGeofence) return notLinkedError();
    return NativeGeofence.stop().then(() => {
      console.log('🛑 react-native-geofence-manager: Geofencing stopped');
    });
  },

  onEnter: (cb: (region: GeofenceEventRegion) => void) =>
    emitter?.addListener('onEnter', cb as any) ?? { remove: () => {} },

  onExit: (cb: (region: GeofenceEventRegion) => void) =>
    emitter?.addListener('onExit', cb as any) ?? { remove: () => {} },

  onDwell: (cb: (region: GeofenceEventRegion) => void) =>
    emitter?.addListener('onDwell', cb as any) ?? { remove: () => {} },

  registerBackgroundHandler: (handler: GeofenceBackgroundHandler): void => {
    if (Platform.OS !== 'android') {
      return;
    }
    AppRegistry.registerHeadlessTask('GeofenceHeadlessTask', () => handler);
  },

  isActive: (): Promise<boolean> => {
    if (!NativeGeofence) return Promise.resolve(false);
    return NativeGeofence.isActive();
  },

  getActiveRegions: (): Promise<Region[]> => {
    if (!NativeGeofence) return Promise.resolve([]);
    return NativeGeofence.getActiveRegions();
  },
};

export type { Region, GeofenceOptions } from './NativeGeofenceManager';
