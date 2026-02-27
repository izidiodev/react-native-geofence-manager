import { TurboModuleRegistry, type TurboModule } from 'react-native';
import type { GeofenceModel } from './models/index';



export interface Spec extends TurboModule {
  addGeofences(geofences: ReadonlyArray<GeofenceModel>): Promise<boolean>;
  removeAllGeofences(): Promise<boolean>;
}

export default TurboModuleRegistry.getEnforcing<Spec>('GeofenceManager');
