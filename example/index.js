import { AppRegistry } from 'react-native';
import { registerGeofenceHeadlessTask } from 'react-native-geofence-manager';
import { notifyGeofenceEvent } from './src/notifications';
import App from './src/App';
import { name as appName } from './app.json';

/**
 * Headless task: ao receber evento de geofence (app em background/fechado),
 * exibe notificação local com os dados da geofence disparada.
 */
registerGeofenceHeadlessTask((event) => {
  notifyGeofenceEvent(event).catch(() => {});
});

AppRegistry.registerComponent(appName, () => App);
