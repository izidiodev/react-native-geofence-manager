/**
 * Logger do example com tag fixa para filtrar no logcat.
 *
 * Comando único para ver só logs da lib (nativo) e do example (JS):
 *   adb logcat GeofenceManager:V ReactNativeJS:V *:S
 *
 * Lib = tag "GeofenceManager"; Example = tag "ReactNativeJS" com texto "[GeofenceExample]".
 */
export const LOG_TAG = 'GeofenceExample';

export function log(msg, ...args) {
  console.log(`[${LOG_TAG}] ${msg}`, ...args);
}

export function warn(msg, ...args) {
  console.warn(`[${LOG_TAG}] ${msg}`, ...args);
}

export function error(msg, ...args) {
  console.error(`[${LOG_TAG}] ${msg}`, ...args);
}
