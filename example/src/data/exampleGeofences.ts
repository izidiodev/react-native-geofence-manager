import type { GeofenceModel } from 'react-native-geofence-manager';

/**
 * Example geofences used by the demo app. Replace with your own coordinates.
 */
export const exampleGeofences: GeofenceModel[] = [
  {
    id: '1',
    name: 'Sample location A',
    latitude: -10.996016,
    longitude: -44.508953,
    radius: 100,
  },
  {
    id: '2',
    name: 'Sample location B',
    latitude: -11.010147,
    longitude: -44.509482,
    radius: 100,
  },
];
