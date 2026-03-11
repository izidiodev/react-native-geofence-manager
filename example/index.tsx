import { AppRegistry } from 'react-native';
import {
  registerGeofenceHeadlessTask,
  type GeofenceEvent,
} from 'react-native-geofence-manager';
import { notifyGeofenceEvent } from './src/services/notifications';
import { logger } from './src/shared/logger';
import App from './src/app/App';
import { name as appName } from './app.json';

/**
 * Headless task: when a geofence event is received (app in background or killed),
 * shows a local notification with the triggered geofence data.
 */
registerGeofenceHeadlessTask((event: GeofenceEvent) => {
  notifyGeofenceEvent(event).catch((err) => {
    logger.warn('Headless geofence notification failed', err);
  });
});

AppRegistry.registerComponent(appName, () => App);
