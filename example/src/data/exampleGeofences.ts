import type { GeofenceModel } from 'react-native-geofence-manager';

/**
 * Example geofences used by the demo app. Replace with your own coordinates.
 */
export const exampleGeofences: GeofenceModel[] = [
  {
    id: '1',
    latitude: -10.996016,
    longitude: -44.508953,
    radius: 100,
    enter: {
      id: '1-enter',
      title: 'Entrou na área A',
      description: 'Você entrou no sample A',
    },
    exit: {
      id: '1-exit',
      title: 'Saiu da área A',
      description: 'Você saiu do sample A',
    },
  },
  {
    id: '2',
    latitude: -11.010147,
    longitude: -44.509482,
    radius: 100,
    enter: {
      id: '2-enter',
      title: 'Entrou na área B',
      description: 'Você entrou no sample B',
    },
  },
];
