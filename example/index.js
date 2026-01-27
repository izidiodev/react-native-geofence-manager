import { AppRegistry } from 'react-native';
import App from './src/App';
import { name as appName } from './app.json';
import { GeofenceManager } from 'react-native-geofence-manager';

GeofenceManager.registerBackgroundHandler(async (event) => {
  console.log('[Background] Geofence event:', event);
  await new Promise((resolve) => setTimeout(resolve, 1000));
});

AppRegistry.registerComponent(appName, () => App);
