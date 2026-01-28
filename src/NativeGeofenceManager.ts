import { TurboModuleRegistry, type TurboModule } from 'react-native';

export type Region = {
  id: string;
  name: string;
  data: string;
  latitude: number;
  longitude: number;
  radius?: number;
};

export type GeofenceOptions = {
  dwellDelay?: number;
  headlessTaskTimeout?: number;
};

export interface Spec extends TurboModule {
  start(regions: Region[], options?: GeofenceOptions): Promise<void>;
  stop(): Promise<void>;
  isActive(): Promise<boolean>;
  getActiveRegions(): Promise<Region[]>;
}

const NativeModule = TurboModuleRegistry.get<Spec>('GeofenceManager');

if (NativeModule) {
  console.log('✅ react-native-geofence-manager: Native module linked successfully');
} else {
  console.warn(
    '❌ react-native-geofence-manager: Native module not found. Make sure you rebuilt the app after installing the package.'
  );
}

export default NativeModule as Spec;
