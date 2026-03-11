import { AppRegistry } from 'react-native';
import { registerGeofenceHeadlessTask } from 'react-native-geofence-manager';
import { notifyGeofenceEvent } from './src/notifications';
import { log, warn } from './src/logger';
import App from './src/App';
import { name as appName } from './app.json';

/**
 * Headless task: ao receber evento de geofence (app em background/fechado),
 * exibe notificação local com os dados da geofence disparada.
 * Erros são logados e não derrubam o processo.
 */
registerGeofenceHeadlessTask((event) => {
  log('Headless task: evento recebido', event?.geofenceId, event?.event);
  notifyGeofenceEvent(event).catch((err) => {
    warn('Headless task: falha ao exibir notificação', err);
  });
});

AppRegistry.registerComponent(appName, () => App);
