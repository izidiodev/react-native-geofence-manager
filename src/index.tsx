import NativeGeofence, {
  type Region,
  type GeofenceOptions,
} from './NativeGeofenceManager';
import { NativeEventEmitter } from 'react-native';

const emitter = new NativeEventEmitter(NativeGeofence as any);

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
  start: (regions: Region[], options?: GeofenceOptions): Promise<void> =>
    NativeGeofence.start(regions, options ?? {}),

  stop: NativeGeofence.stop,

  onEnter: (cb: (region: GeofenceEventRegion) => void) =>
    emitter.addListener('onEnter', cb as any),

  onExit: (cb: (region: GeofenceEventRegion) => void) =>
    emitter.addListener('onExit', cb as any),

  onDwell: (cb: (region: GeofenceEventRegion) => void) =>
    emitter.addListener('onDwell', cb as any),

  registerBackgroundHandler: (_handler: GeofenceBackgroundHandler): void => {},
};

export type { Region, GeofenceOptions } from './NativeGeofenceManager';
