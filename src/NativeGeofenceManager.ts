import { TurboModuleRegistry, type TurboModule } from 'react-native';

export type Region = {
  id: string;
  name: string;
  data: string;
  latitude: number;
  longitude: number;
  /** Raio da geofence em metros (default: 150m) */
  radius?: number;
};

export type GeofenceOptions = {
  /** Tempo de permanência antes de disparar DWELL (default: 5000ms) */
  dwellDelay?: number;
  /** Timeout para headless task em background (default: 10000ms = 10s) */
  headlessTaskTimeout?: number;
  /**
   * Tempo de resposta para notificações de geofence em ms (default: 300000ms = 5min)
   * - 0 = mais rápido, mais bateria (~24-72%/dia)
   * - 300000 = economia de bateria (padrão, ~3-7%/dia)
   * - 900000 = máxima economia (~1-2%/dia)
   */
  notificationResponsiveness?: number;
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
