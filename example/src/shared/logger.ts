/**
 * Simple logger for the example app. Use instead of swallowing errors in .catch().
 */

const PREFIX = '[GeofenceExample]';

export const logger = {
  warn(message: string, error?: unknown): void {
    if (typeof __DEV__ !== 'undefined' && __DEV__) {
      if (error !== undefined) {
        console.warn(`${PREFIX} ${message}`, error);
      } else {
        console.warn(`${PREFIX} ${message}`);
      }
    }
  },
  error(message: string, error?: unknown): void {
    if (error !== undefined) {
      console.error(`${PREFIX} ${message}`, error);
    } else {
      console.error(`${PREFIX} ${message}`);
    }
  },
};
