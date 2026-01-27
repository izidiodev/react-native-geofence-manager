import { TurboModuleRegistry, type TurboModule } from 'react-native';

export type Region = {
  id: string;
  name: string;
  city: string;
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
}

export default TurboModuleRegistry.getEnforcing<Spec>('GeofenceManager');
